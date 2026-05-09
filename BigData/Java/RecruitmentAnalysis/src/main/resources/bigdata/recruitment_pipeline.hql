SET hive.execution.engine=mr;
CREATE DATABASE IF NOT EXISTS __HIVE_DATABASE__;
USE __HIVE_DATABASE__;

DROP TABLE IF EXISTS ods_jobs;
CREATE EXTERNAL TABLE ods_jobs (
  job_id STRING,
  job_title STRING,
  job_category STRING,
  company_name STRING,
  company_size STRING,
  company_type STRING,
  city STRING,
  education STRING,
  experience STRING,
  salary_min INT,
  salary_max INT,
  salary_avg INT,
  skills STRING,
  job_description STRING,
  requirements_text STRING,
  publish_date STRING,
  views INT,
  applications INT
)
ROW FORMAT SERDE 'org.apache.hadoop.hive.serde2.OpenCSVSerde'
WITH SERDEPROPERTIES (
  'separatorChar' = ',',
  'quoteChar' = '"',
  'escapeChar' = '\\'
)
STORED AS TEXTFILE
LOCATION '__HDFS_INPUT_DIR__/jobs'
TBLPROPERTIES ('skip.header.line.count'='1');

DROP TABLE IF EXISTS ods_candidates;
CREATE EXTERNAL TABLE ods_candidates (
  candidate_id STRING,
  name STRING,
  age INT,
  gender STRING,
  education STRING,
  experience STRING,
  current_city STRING,
  preferred_cities STRING,
  preferred_categories STRING,
  skills STRING,
  expected_salary_min INT,
  expected_salary_max INT,
  expected_salary_avg INT,
  self_introduction STRING,
  registration_date STRING
)
ROW FORMAT SERDE 'org.apache.hadoop.hive.serde2.OpenCSVSerde'
WITH SERDEPROPERTIES (
  'separatorChar' = ',',
  'quoteChar' = '"',
  'escapeChar' = '\\'
)
STORED AS TEXTFILE
LOCATION '__HDFS_INPUT_DIR__/candidates'
TBLPROPERTIES ('skip.header.line.count'='1');

DROP TABLE IF EXISTS ods_applications;
CREATE EXTERNAL TABLE ods_applications (
  application_id STRING,
  job_id STRING,
  candidate_id STRING,
  application_date STRING,
  skill_match_score DOUBLE,
  salary_match_score DOUBLE,
  education_match_score DOUBLE,
  experience_match_score DOUBLE,
  total_match_score DOUBLE,
  is_matched INT,
  status STRING
)
ROW FORMAT SERDE 'org.apache.hadoop.hive.serde2.OpenCSVSerde'
WITH SERDEPROPERTIES (
  'separatorChar' = ',',
  'quoteChar' = '"',
  'escapeChar' = '\\'
)
STORED AS TEXTFILE
LOCATION '__HDFS_INPUT_DIR__/applications'
TBLPROPERTIES ('skip.header.line.count'='1');

DROP TABLE IF EXISTS ads_city_job_count;
CREATE TABLE ads_city_job_count AS
SELECT city, COUNT(1) AS job_count
FROM ods_jobs
GROUP BY city;

DROP TABLE IF EXISTS ads_skill_top;
CREATE TABLE ads_skill_top AS
SELECT TRIM(skill) AS skill, COUNT(1) AS skill_count
FROM ods_jobs
LATERAL VIEW explode(split(skills, ',')) tmp AS skill
GROUP BY TRIM(skill)
ORDER BY skill_count DESC;

DROP TABLE IF EXISTS ads_category_salary_avg;
CREATE TABLE ads_category_salary_avg AS
SELECT job_category, ROUND(AVG(salary_avg), 2) AS avg_salary
FROM ods_jobs
GROUP BY job_category;

DROP TABLE IF EXISTS ads_application_trend;
CREATE TABLE ads_application_trend AS
SELECT application_date, COUNT(1) AS total_count
FROM ods_applications
GROUP BY application_date;

DROP TABLE IF EXISTS ads_match_rate;
CREATE TABLE ads_match_rate AS
SELECT j.job_category,
       COUNT(1) AS total_count,
       SUM(CASE WHEN a.is_matched = 1 THEN 1 ELSE 0 END) AS matched_count,
       ROUND(SUM(CASE WHEN a.is_matched = 1 THEN 1 ELSE 0 END) / COUNT(1), 4) AS match_rate
FROM ods_applications a
JOIN ods_jobs j ON a.job_id = j.job_id
GROUP BY j.job_category;
