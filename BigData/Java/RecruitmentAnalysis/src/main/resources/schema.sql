CREATE TABLE IF NOT EXISTS raw_jobs (
    job_id VARCHAR(64) PRIMARY KEY,
    job_title VARCHAR(255),
    job_category VARCHAR(100),
    company_name VARCHAR(255),
    company_size VARCHAR(100),
    company_type VARCHAR(100),
    city VARCHAR(100),
    education VARCHAR(100),
    experience VARCHAR(100),
    salary_min INT,
    salary_max INT,
    salary_avg INT,
    skills TEXT,
    job_description TEXT,
    requirements_text TEXT,
    publish_date DATE,
    views INT,
    applications INT
);

CREATE TABLE IF NOT EXISTS raw_candidates (
    candidate_id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(255),
    age INT,
    gender VARCHAR(20),
    education VARCHAR(100),
    experience VARCHAR(100),
    current_city VARCHAR(100),
    preferred_cities TEXT,
    preferred_categories TEXT,
    skills TEXT,
    expected_salary_min INT,
    expected_salary_max INT,
    expected_salary_avg INT,
    self_introduction TEXT,
    registration_date DATE
);

CREATE TABLE IF NOT EXISTS raw_applications (
    application_id VARCHAR(64) PRIMARY KEY,
    job_id VARCHAR(64),
    candidate_id VARCHAR(64),
    application_date DATE,
    skill_match_score DECIMAL(10,4),
    salary_match_score DECIMAL(10,4),
    education_match_score DECIMAL(10,4),
    experience_match_score DECIMAL(10,4),
    total_match_score DECIMAL(10,4),
    is_matched TINYINT,
    status VARCHAR(50),
    INDEX idx_app_job_id (job_id),
    INDEX idx_app_candidate_id (candidate_id)
);
