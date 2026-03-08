package com.example.ml

import org.apache.spark.ml.evaluation.RegressionEvaluator
import org.apache.spark.ml.feature.{OneHotEncoder, StandardScaler, StringIndexer, VectorAssembler}
import org.apache.spark.ml.param.shared.HasOutputCol
import org.apache.spark.ml.regression.RandomForestRegressor
import org.apache.spark.ml.util.DefaultParamsWritable
import org.apache.spark.ml.{Pipeline, PipelineModel, PipelineStage}
import org.apache.spark.sql.functions.{abs, col, expr, log1p}
import org.apache.spark.sql.types.DoubleType
import org.apache.spark.sql.{DataFrame, SaveMode, SparkSession}

object MusicViewsRegression {
  def main(args: Array[String]): Unit = {
    val inputPath: String = if (args.nonEmpty) args(0) else "../data/music.csv"
    val spark: SparkSession = SparkSession.builder().appName("MusicViewsRegression").getOrCreate()
    spark.sparkContext.setLogLevel("ERROR")
    val raw: DataFrame = spark.read.option("header", "true").option("inferSchema", "true").option("multiLine", "true").option("escape", "\"").option("mode", "PERMISSIVE").csv(inputPath)

    val numColsRaw: Array[String] = Array(
      "Danceability",
      "Energy",
      "Loudness",
      "Speechiness",
      "Acousticness",
      "Instrumentalness",
      "Liveness",
      "Valence",
      "Tempo",
      "Duration_ms"
    )

    val base: DataFrame = raw.select(
      (numColsRaw.map(c => col(c).cast(DoubleType)) :+
        col("Key").cast("string").alias("Key_str") :+
        col("Views").cast(DoubleType).alias("label_views") :+
        col("Track").cast("string").alias("Track")): _*
    )

    val df: DataFrame = base
      .withColumn("Tempo_log", log1p(col("Tempo")))
      .withColumn("Duration_ms_log", log1p(col("Duration_ms")))
      .withColumn("label", log1p(col("label_views")))
      .na.drop("any", Array(
        "Danceability", "Energy", "Loudness", "Speechiness", "Acousticness", "Instrumentalness", "Liveness", "Valence",
        "Tempo_log", "Duration_ms_log", "Key_str", "label", "label_views"
      ))

    val keyIndexer: StringIndexer = new StringIndexer().setInputCol("Key_str").setOutputCol("Key_index").setHandleInvalid("keep")
    val keyEncoder: OneHotEncoder = new OneHotEncoder().setInputCol("Key_index").setOutputCol("Key_ohe")

    val numCols: Array[String] = Array(
      "Danceability", "Energy", "Loudness", "Speechiness", "Acousticness", "Instrumentalness", "Liveness", "Valence",
      "Tempo_log", "Duration_ms_log"
    )
    val assemblerNum: VectorAssembler = new VectorAssembler().setInputCols(numCols).setOutputCol("features_num_raw")
    val scaler: StandardScaler = new StandardScaler().setInputCol("features_num_raw").setOutputCol("features_num").setWithMean(true).setWithStd(true)
    val assemblerAll: VectorAssembler = new VectorAssembler().setInputCols(Array("features_num", "Key_ohe")).setOutputCol("features")

    val baseStages: Array[PipelineStage with HasOutputCol with DefaultParamsWritable] = Array(keyIndexer, keyEncoder, assemblerNum, scaler, assemblerAll)
    val rf: RandomForestRegressor = new RandomForestRegressor().setFeaturesCol("features").setLabelCol("label").setNumTrees(400).setMaxDepth(9).setFeatureSubsetStrategy("auto").setSeed(42)
    val pipelineRF: Pipeline = new Pipeline().setStages(baseStages :+ rf)

    val Array(train, test) = df.randomSplit(Array(0.8, 0.2), 42)

    val modelRF: PipelineModel = pipelineRF.fit(train)
    val predsRF: DataFrame = modelRF.transform(test)
    val result: DataFrame = predsRF.select("Track", "label", "prediction")

    result.show(10)
    val url = "jdbc:mysql://master:3306/echarts?characterEncoding=UTF-8&useUnicode=true&serverTimezone=UTC&useSSL=false&allowPublicKeyRetrieval=true&useJDBCCompliantTimezoneShift=true&useLegacyDatetimeCode=false&socketTimeout=30000&connectTimeout=30000&characterSetResults=utf8mb4&connectionCollation=utf8mb4_unicode_ci&createDatabaseIfNotExist=true"
    val username = "root"
    val password = "123456"

    result.write
      .format("jdbc")
      .option("url", url)
      .option("driver", "com.mysql.cj.jdbc.Driver")
      .option("dbtable", "predict_result")
      .option("user", username)
      .option("password", password)
      .mode(SaveMode.Overwrite)
      .save()
    val predsRFViews: DataFrame = predsRF.withColumn("prediction_views", expr("exp(prediction) - 1"))

    val rmseLogRF: Double = new RegressionEvaluator().setLabelCol("label").setPredictionCol("prediction").setMetricName("rmse").evaluate(predsRFViews)
    val r2LogRF: Double = new RegressionEvaluator().setLabelCol("label").setPredictionCol("prediction").setMetricName("r2").evaluate(predsRFViews)
    val maeLogRF: Double = new RegressionEvaluator().setLabelCol("label").setPredictionCol("prediction").setMetricName("mae").evaluate(predsRFViews)

    val rmseViewsRF: Double = new RegressionEvaluator().setLabelCol("label_views").setPredictionCol("prediction_views").setMetricName("rmse").evaluate(predsRFViews)
    val r2ViewsRF: Double = new RegressionEvaluator().setLabelCol("label_views").setPredictionCol("prediction_views").setMetricName("r2").evaluate(predsRFViews)
    val maeViewsRF: Double = new RegressionEvaluator().setLabelCol("label_views").setPredictionCol("prediction_views").setMetricName("mae").evaluate(predsRFViews)
    val medAERF: Double = predsRFViews.select(abs(col("label_views") - col("prediction_views")).alias("abs_error")).agg(expr("percentile_approx(abs_error, 0.5)").alias("medAE")).first().getDouble(0)

    println(s"RF_params_numTrees=${rf.getNumTrees}")
    println(s"RF_params_maxDepth=${rf.getMaxDepth}")
    println(s"RF_params_featureSubsetStrategy=${rf.getFeatureSubsetStrategy}")
    println(s"RF_RMSE_log=$rmseLogRF")
    println(s"RF_R2_log=$r2LogRF")
    println(s"RF_MAE_log=$maeLogRF")
    println(s"RF_RMSE_views=$rmseViewsRF")
    println(s"RF_R2_views=$r2ViewsRF")
    println(s"RF_MAE_views=$maeViewsRF")
    println(s"RF_MedianAE_views=$medAERF")

    spark.stop()
  }
}
