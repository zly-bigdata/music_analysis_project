package com.example;

import com.example.model.MusicCsvRecord;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.DoubleWritable;
import org.apache.hadoop.io.LongWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.Mapper;
import org.apache.hadoop.mapreduce.Reducer;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.mapreduce.lib.output.MultipleOutputs;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class AlbumTypeStatsDriver {
    public static void main(String[] args) throws Exception {
        if (args == null || args.length == 0) args = new String[]{"../data/music.csv", "output/music/album_type"};

        Configuration conf = new Configuration();
        Job job = Job.getInstance(conf, "AlbumTypeStats");

        job.setJarByClass(AlbumTypeStatsDriver.class);
        job.setMapperClass(AlbumTypeMapper.class);
        job.setReducerClass(AlbumTypeReducer.class);

        job.setMapOutputKeyClass(Text.class);
        job.setMapOutputValueClass(DoubleWritable.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);

        FileInputFormat.addInputPath(job, new Path(args[0]));
        Path outPath = new Path(args[1]);
        FileSystem fs = FileSystem.get(conf);
        if (fs.exists(outPath)) fs.delete(outPath, true);
        FileOutputFormat.setOutputPath(job, outPath);

        MultipleOutputs.addNamedOutput(job, "countByType", org.apache.hadoop.mapreduce.lib.output.TextOutputFormat.class, Text.class, Text.class);
        MultipleOutputs.addNamedOutput(job, "viewsByTypeSorted", org.apache.hadoop.mapreduce.lib.output.TextOutputFormat.class, Text.class, Text.class);

        System.exit(job.waitForCompletion(true) ? 0 : 1);
    }

    public static class AlbumTypeMapper extends Mapper<LongWritable, Text, Text, DoubleWritable> {
        private final Text outKey = new Text();
        private final DoubleWritable outVal = new DoubleWritable();

        @Override
        protected void map(LongWritable key, Text value, Context context) throws IOException, InterruptedException {
            MusicCsvRecord rec = MusicCsvRecord.parse(value.toString());
            if (rec == null) return;
            this.outKey.set(rec.albumType);
            this.outVal.set(rec.views);
            context.write(this.outKey, this.outVal);
        }
    }

    public static class AlbumTypeReducer extends Reducer<Text, DoubleWritable, Text, Text> {
        private final List<TypeStat> stats = new ArrayList<>();
        private MultipleOutputs<Text, Text> mos;

        @Override
        protected void setup(Context context) {
            this.mos = new MultipleOutputs<>(context);
        }

        @Override
        protected void reduce(Text key, Iterable<DoubleWritable> values, Context context) throws IOException, InterruptedException {
            long count = 0L;
            double viewsSum = 0.0;
            for (DoubleWritable v : values) { viewsSum += v.get(); count++; }
            this.stats.add(new TypeStat(key.toString(), count, viewsSum));
            this.mos.write("countByType", new Text(key.toString()), new Text(String.valueOf(count)));
        }

        @Override
        protected void cleanup(Context context) throws IOException, InterruptedException {
            this.stats.sort(Comparator.comparingDouble((TypeStat t) -> t.viewsSum).reversed());
            for (TypeStat t : this.stats) {
                String billions = String.format("%.1f", t.viewsSum / 1_000_000_000.0);
                this.mos.write("viewsByTypeSorted", new Text(t.type), new Text(billions));
            }
            this.mos.close();
        }

        private static class TypeStat { final String type; final long count; final double viewsSum; TypeStat(String type,long count,double viewsSum){this.type=type;this.count=count;this.viewsSum=viewsSum;} }
    }
}