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
        if (!configuredPath.isAbsolute()) {
            candidates.add(Path.of(System.getProperty("user.dir"), configured).normalize());
        }
        candidates.add(Path.of(System.getProperty("user.dir"), "..", "..", "岗位数据").normalize());
        candidates.add(Path.of(System.getProperty("user.dir"), "..", "岗位数据").normalize());
        candidates.add(Path.of("d:\\GitHub-LocalStore\\local-store-1\\BigData\\岗位数据").normalize());
        candidates.add(Path.of("d:\\GitHub-LocalStore\\local-store-1\\BigData\\data").normalize());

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
                getValue(record, "job_id"), getValue(record, "job_title"), getValue(record, "job_category"), getValue(record, "company_name"),
                getValue(record, "company_size"), getValue(record, "company_type"), getValue(record, "city"), getValue(record, "education"),
                getValue(record, "experience"), parseInt(getValue(record, "salary_min")), parseInt(getValue(record, "salary_max")), parseInt(getValue(record, "salary_avg")),
                getValue(record, "skills"), getValue(record, "job_description"), getValue(record, "requirements"), parseSlashDate(getValue(record, "publish_date")),
                parseInt(getValue(record, "views")), parseInt(getValue(record, "applications"))
        };
    }

    private Object[] mapCandidate(CSVRecord record) {
        return new Object[]{
                getValue(record, "candidate_id"), getValue(record, "name"), parseInt(getValue(record, "age")), getValue(record, "gender"), getValue(record, "education"),
                getValue(record, "experience"), getValue(record, "current_city"), getValue(record, "preferred_cities"), getValue(record, "preferred_categories"),
                getValue(record, "skills"), parseInt(getValue(record, "expected_salary_min")), parseInt(getValue(record, "expected_salary_max")),
                parseInt(getValue(record, "expected_salary_avg")), getValue(record, "self_introduction"), parseDashDate(getValue(record, "registration_date"))
        };
    }

    private Object[] mapApplication(CSVRecord record) {
        return new Object[]{
                getValue(record, "application_id"), getValue(record, "job_id"), getValue(record, "candidate_id"), parseSlashDate(getValue(record, "application_date")),
                parseDouble(getValue(record, "skill_match_score")), parseDouble(getValue(record, "salary_match_score")), parseDouble(getValue(record, "education_match_score")),
                parseDouble(getValue(record, "experience_match_score")), parseDouble(getValue(record, "total_match_score")), parseInt(getValue(record, "is_matched")), getValue(record, "status")
        };
    }

    private String getValue(CSVRecord record, String header) {
        if (record.isMapped(header)) {
            return record.get(header);
        }
        String bomHeader = "\uFEFF" + header;
        if (record.isMapped(bomHeader)) {
            return record.get(bomHeader);
        }
        throw new IllegalArgumentException("CSV 缺少字段：" + header + "，可用字段：" + record.toMap().keySet());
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
