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

public class EdSheeranTopDriver {
    public static void main(String[] args) throws Exception {
        if (args == null || args.length == 0) args = new String[]{"../data/music.csv", "output/music/ed_sheeran_top"};

        Configuration conf = new Configuration();
        Job job = Job.getInstance(conf, "EdSheeranTop");

        job.setJarByClass(EdSheeranTopDriver.class);
        job.setMapperClass(ESMapper.class);
        job.setReducerClass(ESReducer.class);

        job.setMapOutputKeyClass(Text.class);
        job.setMapOutputValueClass(TotalWritable.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);

        job.setNumReduceTasks(1);

        FileInputFormat.addInputPath(job, new Path(args[0]));
        Path outPath = new Path(args[1]);
        FileSystem fs = FileSystem.get(conf);
        if (fs.exists(outPath)) fs.delete(outPath, true);
        FileOutputFormat.setOutputPath(job, outPath);

        MultipleOutputs.addNamedOutput(job, "totalListened", org.apache.hadoop.mapreduce.lib.output.TextOutputFormat.class, Text.class, Text.class);

        System.exit(job.waitForCompletion(true) ? 0 : 1);
    }

    public static class ESMapper extends Mapper<LongWritable, Text, Text, TotalWritable> {
        private final Text outKey = new Text();
        private final TotalWritable outVal = new TotalWritable();

        @Override
        protected void map(LongWritable key, Text value, Context context) throws IOException, InterruptedException {
            MusicCsvRecord rec = MusicCsvRecord.parse(value.toString());
            if (rec == null) return;
            System.out.println(rec);
            if (!"Ed Sheeran".equals(rec.artist)) return;
            this.outKey.set(rec.track);
            this.outVal.set(rec.views + rec.stream);
            context.write(this.outKey, this.outVal);
        }
    }

    public static class ESReducer extends Reducer<Text, TotalWritable, Text, Text> {
        private MultipleOutputs<Text, Text> mos;

        @Override
        protected void setup(Context context) {
            this.mos = new MultipleOutputs<>(context);
        }

        @Override
        protected void reduce(Text key, Iterable<TotalWritable> values, Context context) throws IOException, InterruptedException {
            double total = 0.0;
            for (TotalWritable v : values) total += v.total;
            String formatted = String.format("%.1f", total / 1_000_000_000.0);
            this.mos.write("totalListened", key, new Text(formatted));
        }

        @Override
        protected void cleanup(Context context) throws IOException, InterruptedException {
            this.mos.close();
        }
    }

    public static class TotalWritable implements Writable {
        double total;
        public TotalWritable() {}
        void set(double total) { this.total = total; }

        @Override
        public void write(DataOutput out) throws IOException {
            out.writeDouble(this.total);
        }

        @Override
        public void readFields(DataInput in) throws IOException {
            this.total = in.readDouble();
        }
    }
}