package com.example;

import com.example.model.MusicCsvRecord;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.LongWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.io.Writable;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.Mapper;
import org.apache.hadoop.mapreduce.Reducer;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.mapreduce.lib.output.MultipleOutputs;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

public class ArtistTop10Driver {
    public static void main(String[] args) throws Exception {
        if (args == null || args.length == 0) args = new String[]{"../data/music.csv", "output/music/artist_top10"};

        Configuration conf = new Configuration();
        Job job = Job.getInstance(conf, "ArtistTop10");

        job.setJarByClass(ArtistTop10Driver.class);
        job.setMapperClass(ArtistMapper.class);
        job.setReducerClass(ArtistReducer.class);

        job.setMapOutputKeyClass(Text.class);
        job.setMapOutputValueClass(DualStats.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);

        job.setNumReduceTasks(1);

        FileInputFormat.addInputPath(job, new Path(args[0]));
        Path outPath = new Path(args[1]);
        FileSystem fs = FileSystem.get(conf);
        if (fs.exists(outPath)) fs.delete(outPath, true);
        FileOutputFormat.setOutputPath(job, outPath);

        MultipleOutputs.addNamedOutput(job, "totalListened", org.apache.hadoop.mapreduce.lib.output.TextOutputFormat.class, Text.class, Text.class);
        MultipleOutputs.addNamedOutput(job, "youtubeViews", org.apache.hadoop.mapreduce.lib.output.TextOutputFormat.class, Text.class, Text.class);
        MultipleOutputs.addNamedOutput(job, "spotifyStream", org.apache.hadoop.mapreduce.lib.output.TextOutputFormat.class, Text.class, Text.class);

        System.exit(job.waitForCompletion(true) ? 0 : 1);
    }

    public static class ArtistMapper extends Mapper<LongWritable, Text, Text, DualStats> {
        private final Text outKey = new Text();
        private final DualStats outVal = new DualStats();

        @Override
        protected void map(LongWritable key, Text value, Context context) throws IOException, InterruptedException {
            MusicCsvRecord rec = MusicCsvRecord.parse(value.toString());
            if (rec == null) return;
            this.outKey.set(rec.artist);
            this.outVal.set(rec.views, rec.stream);
            context.write(this.outKey, this.outVal);
        }
    }

    public static class ArtistReducer extends Reducer<Text, DualStats, Text, Text> {
        private MultipleOutputs<Text, Text> mos;

        @Override
        protected void setup(Context context) {
            this.mos = new MultipleOutputs<>(context);
        }

        @Override
        protected void reduce(Text key, Iterable<DualStats> values, Context context) throws IOException, InterruptedException {
            double views = 0.0, stream = 0.0;
            for (DualStats v : values) { views += v.views; stream += v.stream; }
            String totalStr = String.format("%.1f", (views + stream) / 1_000_000_000.0);
            String viewsStr = String.format("%.1f", views / 1_000_000_000.0);
            String streamStr = String.format("%.1f", stream / 1_000_000_000.0);
            this.mos.write("totalListened", key, new Text(totalStr));
            this.mos.write("youtubeViews", key, new Text(viewsStr));
            this.mos.write("spotifyStream", key, new Text(streamStr));
        }

        @Override
        protected void cleanup(Context context) throws IOException, InterruptedException {
            this.mos.close();
        }
    }

    public static class DualStats implements Writable {
        double views; double stream;
        public DualStats() {}
        void set(double views, double stream) { this.views=views; this.stream=stream; }

        @Override
        public void write(DataOutput out) throws IOException {
            out.writeDouble(this.views);
            out.writeDouble(this.stream);
        }

        @Override
        public void readFields(DataInput in) throws IOException {
            this.views = in.readDouble();
            this.stream = in.readDouble();
        }
    }
}