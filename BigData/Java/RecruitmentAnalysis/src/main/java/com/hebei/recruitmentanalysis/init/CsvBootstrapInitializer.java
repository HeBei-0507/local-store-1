package com.hebei.recruitmentanalysis.init;

import com.hebei.recruitmentanalysis.config.AppProperties;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class CsvBootstrapInitializer {

    private static final DateTimeFormatter SLASH_DATE = DateTimeFormatter.ofPattern("yyyy/M/d");
    private static final DateTimeFormatter DASH_DATE = DateTimeFormatter.ofPattern("yyyy-M-d");

    private final JdbcTemplate jdbcTemplate;
    private final AppProperties appProperties;

    @PostConstruct
    public void init() throws IOException {
        if (!appProperties.getBootstrap().isEnabled()) {
            return;
        }
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM raw_jobs", Integer.class);
        if (count != null && count > 0 && !appProperties.getBootstrap().isForceRefresh()) {
            return;
        }
        clearTables();
        Path dataDir = resolveDataDir();
        importJobs(dataDir.resolve("jobs.csv"));
        importCandidates(dataDir.resolve("candidates.csv"));
        importApplications(dataDir.resolve("applications.csv"));
    }

    private Path resolveDataDir() {
        String configured = appProperties.getDataDir();
        Path configuredPath = Path.of(configured).normalize();
        List<Path> candidates = new ArrayList<>();
        candidates.add(configuredPath);
        candidates.add(Path.of(System.getProperty("user.dir"), configured).normalize());
        candidates.add(Path.of(System.getProperty("user.dir"), "..", "..", "岗位数据").normalize());
        candidates.add(Path.of(System.getProperty("user.dir"), "..", "岗位数据").normalize());
        candidates.add(Path.of("d:\\GitHub-LocalStore\\local-store-1\\BigData\\岗位数据").normalize());

        for (Path candidate : candidates) {
            if (Files.exists(candidate.resolve("jobs.csv"))
                    && Files.exists(candidate.resolve("candidates.csv"))
                    && Files.exists(candidate.resolve("applications.csv"))) {
                return candidate;
            }
        }

        throw new IllegalStateException("未找到岗位数据目录，请确认 jobs.csv、candidates.csv、applications.csv 存在。已尝试路径：" + candidates);
    }

    private void clearTables() {
        jdbcTemplate.execute("DELETE FROM raw_applications");
        jdbcTemplate.execute("DELETE FROM raw_candidates");
        jdbcTemplate.execute("DELETE FROM raw_jobs");
    }

    private void importJobs(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file); CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build().parse(reader)) {
            List<Object[]> batchArgs = parser.getRecords().stream().map(this::mapJob).toList();
            jdbcTemplate.batchUpdate("INSERT INTO raw_jobs(job_id,job_title,job_category,company_name,company_size,company_type,city,education,experience,salary_min,salary_max,salary_avg,skills,job_description,requirements_text,publish_date,views,applications) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)", batchArgs);
        }
    }

    private void importCandidates(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file); CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build().parse(reader)) {
            List<Object[]> batchArgs = parser.getRecords().stream().map(this::mapCandidate).toList();
            jdbcTemplate.batchUpdate("INSERT INTO raw_candidates(candidate_id,name,age,gender,education,experience,current_city,preferred_cities,preferred_categories,skills,expected_salary_min,expected_salary_max,expected_salary_avg,self_introduction,registration_date) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)", batchArgs);
        }
    }

    private void importApplications(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file); CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build().parse(reader)) {
            List<Object[]> batchArgs = parser.getRecords().stream().map(this::mapApplication).toList();
            jdbcTemplate.batchUpdate("INSERT INTO raw_applications(application_id,job_id,candidate_id,application_date,skill_match_score,salary_match_score,education_match_score,experience_match_score,total_match_score,is_matched,status) VALUES (?,?,?,?,?,?,?,?,?,?,?)", batchArgs);
        }
    }

    private Object[] mapJob(CSVRecord record) {
        return new Object[]{
                record.get("job_id"), record.get("job_title"), record.get("job_category"), record.get("company_name"),
                record.get("company_size"), record.get("company_type"), record.get("city"), record.get("education"),
                record.get("experience"), parseInt(record.get("salary_min")), parseInt(record.get("salary_max")), parseInt(record.get("salary_avg")),
                record.get("skills"), record.get("job_description"), record.get("requirements"), parseSlashDate(record.get("publish_date")),
                parseInt(record.get("views")), parseInt(record.get("applications"))
        };
    }

    private Object[] mapCandidate(CSVRecord record) {
        return new Object[]{
                record.get("candidate_id"), record.get("name"), parseInt(record.get("age")), record.get("gender"), record.get("education"),
                record.get("experience"), record.get("current_city"), record.get("preferred_cities"), record.get("preferred_categories"),
                record.get("skills"), parseInt(record.get("expected_salary_min")), parseInt(record.get("expected_salary_max")),
                parseInt(record.get("expected_salary_avg")), record.get("self_introduction"), parseDashDate(record.get("registration_date"))
        };
    }

    private Object[] mapApplication(CSVRecord record) {
        return new Object[]{
                record.get("application_id"), record.get("job_id"), record.get("candidate_id"), parseSlashDate(record.get("application_date")),
                parseDouble(record.get("skill_match_score")), parseDouble(record.get("salary_match_score")), parseDouble(record.get("education_match_score")),
                parseDouble(record.get("experience_match_score")), parseDouble(record.get("total_match_score")), parseInt(record.get("is_matched")), record.get("status")
        };
    }

    private Integer parseInt(String value) {
        return value == null || value.isBlank() ? null : Integer.parseInt(value.trim());
    }

    private Double parseDouble(String value) {
        return value == null || value.isBlank() ? null : Double.parseDouble(value.trim());
    }

    private Date parseSlashDate(String value) {
        return Date.valueOf(LocalDate.parse(value.trim(), SLASH_DATE));
    }

    private Date parseDashDate(String value) {
        return Date.valueOf(LocalDate.parse(value.trim(), DASH_DATE));
    }
}
