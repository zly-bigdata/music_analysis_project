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

public class DanceabilityTop10Driver {
    public static void main(String[] args) throws Exception {
        if (args == null || args.length == 0)
            args = new String[]{"../data/music.csv", "output/music/danceability_top10"};

        Configuration conf = new Configuration();
        Job job = Job.getInstance(conf, "DanceabilityTop10");

        job.setJarByClass(DanceabilityTop10Driver.class);
        job.setMapperClass(DMapper.class);
        job.setReducerClass(DReducer.class);

        job.setMapOutputKeyClass(Text.class);
        job.setMapOutputValueClass(DoubleWritable.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);

        job.setNumReduceTasks(1);

        FileInputFormat.addInputPath(job, new Path(args[0]));
        Path outPath = new Path(args[1]);
        FileSystem fs = FileSystem.get(conf);
        if (fs.exists(outPath)) fs.delete(outPath, true);
        FileOutputFormat.setOutputPath(job, outPath);

        MultipleOutputs.addNamedOutput(job, "viewsHighDanceability", org.apache.hadoop.mapreduce.lib.output.TextOutputFormat.class, Text.class, Text.class);

        System.exit(job.waitForCompletion(true) ? 0 : 1);
    }

    public static class DMapper extends Mapper<LongWritable, Text, Text, DoubleWritable> {
        private final Text outKey = new Text();
        private final DoubleWritable outVal = new DoubleWritable();

        @Override
        protected void map(LongWritable key, Text value, Context context) throws IOException, InterruptedException {
            MusicCsvRecord rec = MusicCsvRecord.parse(value.toString());
            if (rec == null) return;
            this.outKey.set(rec.track + "\t" + String.format("%.3f", rec.danceability));
            this.outVal.set(rec.views);
            context.write(this.outKey, this.outVal);
        }
    }

    public static class DReducer extends Reducer<Text, DoubleWritable, Text, Text> {
        private MultipleOutputs<Text, Text> mos;

        @Override
        protected void setup(Context context) {
            this.mos = new MultipleOutputs<>(context);
        }

        @Override
        protected void reduce(Text key, Iterable<DoubleWritable> values, Context context) throws IOException, InterruptedException {
            String[] parts = key.toString().split("\t", 2);
            String track = parts[0];
            double dance = parts.length > 1 ? this.parseDouble(parts[1]) : 0.0;
            double viewsSum = 0.0;
            for (DoubleWritable v : values) viewsSum += v.get();
            if (dance > 0.9) {
                String formatted = String.format("%.1f", viewsSum / 1_000_000_000.0);
                this.mos.write("viewsHighDanceability", new Text(track + "\t" + String.format("%.3f", dance)), new Text(formatted));
            }
        }

        private double parseDouble(String s) { try { return Double.parseDouble(s); } catch (Exception e) { return 0.0; } }

        @Override
        protected void cleanup(Context context) throws IOException, InterruptedException {
            this.mos.close();
        }
    }
}