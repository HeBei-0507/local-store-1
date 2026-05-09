package com.hebei.recruitmentanalysis.repository.impl;

import com.hebei.recruitmentanalysis.model.vo.DashboardSummaryVO;
import com.hebei.recruitmentanalysis.model.vo.NameValueVO;
import com.hebei.recruitmentanalysis.repository.AnalysisRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class AnalysisRepositoryImpl implements AnalysisRepository {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public DashboardSummaryVO getDashboardSummary() {
        return jdbcTemplate.queryForObject("""
                SELECT
                  (SELECT COUNT(*) FROM raw_jobs) AS job_count,
                  (SELECT COUNT(*) FROM raw_candidates) AS candidate_count,
                  (SELECT COUNT(*) FROM raw_applications) AS application_count,
                  (SELECT COUNT(*) FROM raw_applications WHERE is_matched = 1) AS matched_count,
                  (SELECT ROUND(AVG(salary_avg), 2) FROM raw_jobs) AS average_salary,
                  (SELECT ROUND(AVG(total_match_score), 2) FROM raw_applications) AS average_match_score,
                  (SELECT COUNT(DISTINCT city) FROM raw_jobs) AS city_count,
                  (SELECT COUNT(DISTINCT company_name) FROM raw_jobs) AS company_count
                """, (rs, rowNum) -> DashboardSummaryVO.builder()
                .jobCount(rs.getLong("job_count"))
                .candidateCount(rs.getLong("candidate_count"))
                .applicationCount(rs.getLong("application_count"))
                .matchedCount(rs.getLong("matched_count"))
                .averageSalary(rs.getDouble("average_salary"))
                .averageMatchScore(rs.getDouble("average_match_score"))
                .cityCount(rs.getLong("city_count"))
                .companyCount(rs.getLong("company_count"))
                .build());
    }

    @Override
    public List<NameValueVO> topCityJobs(int limit) {
        return queryNameValue("SELECT city AS name, COUNT(*) AS value FROM raw_jobs GROUP BY city ORDER BY value DESC LIMIT " + limit);
    }

    @Override
    public List<NameValueVO> categoryDistribution() {
        return queryNameValue("SELECT job_category AS name, COUNT(*) AS value FROM raw_jobs GROUP BY job_category ORDER BY value DESC");
    }

    @Override
    public List<NameValueVO> applicationTrend() {
        return queryNameValue("SELECT DATE_FORMAT(application_date, '%m-%d') AS name, COUNT(*) AS value FROM raw_applications GROUP BY application_date ORDER BY application_date");
    }

    @Override
    public List<NameValueVO> topSkills(int limit) {
        return queryNameValue(
                "SELECT TRIM(SUBSTRING_INDEX(SUBSTRING_INDEX(j.skills, ',', n.n), ',', -1)) AS name, COUNT(*) AS value " +
                "FROM raw_jobs j " +
                "JOIN (" +
                " SELECT 1 AS n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL" +
                " SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10" +
                ") n ON CHAR_LENGTH(j.skills) - CHAR_LENGTH(REPLACE(j.skills, ',', '')) >= n.n - 1 " +
                "GROUP BY name HAVING name <> '' ORDER BY value DESC LIMIT " + limit
        );
    }

    @Override
    public List<NameValueVO> educationDistribution() {
        return queryNameValue("SELECT education AS name, COUNT(*) AS value FROM raw_jobs GROUP BY education ORDER BY value DESC");
    }

    @Override
    public List<NameValueVO> experienceDistribution() {
        return queryNameValue("SELECT experience AS name, COUNT(*) AS value FROM raw_jobs GROUP BY experience ORDER BY value DESC");
    }

    @Override
    public List<NameValueVO> categorySalaryAvg() {
        return queryNameValue("SELECT job_category AS name, ROUND(AVG(salary_avg), 2) AS value FROM raw_jobs GROUP BY job_category ORDER BY value DESC");
    }

    @Override
    public List<NameValueVO> companyTypeDistribution() {
        return queryNameValue("SELECT company_type AS name, COUNT(*) AS value FROM raw_jobs GROUP BY company_type ORDER BY value DESC");
    }

    @Override
    public List<NameValueVO> candidateGenderDistribution() {
        return queryNameValue("SELECT gender AS name, COUNT(*) AS value FROM raw_candidates GROUP BY gender ORDER BY value DESC");
    }

    @Override
    public List<NameValueVO> candidateEducationDistribution() {
        return queryNameValue("SELECT education AS name, COUNT(*) AS value FROM raw_candidates GROUP BY education ORDER BY value DESC");
    }

    @Override
    public List<NameValueVO> candidateExperienceDistribution() {
        return queryNameValue("SELECT experience AS name, COUNT(*) AS value FROM raw_candidates GROUP BY experience ORDER BY value DESC");
    }

    @Override
    public List<NameValueVO> preferredCityTop(int limit) {
        return queryNameValue(
                "SELECT city AS name, COUNT(*) AS value FROM (" +
                " SELECT TRIM(SUBSTRING_INDEX(SUBSTRING_INDEX(rc.preferred_cities, ',', n.n), ',', -1)) AS city" +
                " FROM raw_candidates rc" +
                " JOIN (" +
                "  SELECT 1 AS n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5" +
                " ) n ON CHAR_LENGTH(rc.preferred_cities) - CHAR_LENGTH(REPLACE(rc.preferred_cities, ',', '')) >= n.n - 1" +
                ") t WHERE city <> '' GROUP BY city ORDER BY value DESC LIMIT " + limit
        );
    }

    @Override
    public List<NameValueVO> preferredCategoryTop(int limit) {
        return queryNameValue(
                "SELECT category AS name, COUNT(*) AS value FROM (" +
                " SELECT TRIM(SUBSTRING_INDEX(SUBSTRING_INDEX(rc.preferred_categories, ',', n.n), ',', -1)) AS category" +
                " FROM raw_candidates rc" +
                " JOIN (" +
                "  SELECT 1 AS n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5" +
                " ) n ON CHAR_LENGTH(rc.preferred_categories) - CHAR_LENGTH(REPLACE(rc.preferred_categories, ',', '')) >= n.n - 1" +
                ") t WHERE category <> '' GROUP BY category ORDER BY value DESC LIMIT " + limit
        );
    }

    @Override
    public List<NameValueVO> expectedSalaryRange() {
        return queryNameValue("""
                SELECT salary_range AS name, COUNT(*) AS value
                FROM (
                    SELECT CASE
                             WHEN expected_salary_avg < 8000 THEN '8k以下'
                             WHEN expected_salary_avg < 15000 THEN '8k-15k'
                             WHEN expected_salary_avg < 25000 THEN '15k-25k'
                             ELSE '25k以上'
                           END AS salary_range
                    FROM raw_candidates
                ) t
                GROUP BY salary_range
                ORDER BY value DESC
                """);
    }

    @Override
    public List<NameValueVO> applicationStatusDistribution() {
        return queryNameValue("SELECT status AS name, COUNT(*) AS value FROM raw_applications GROUP BY status ORDER BY value DESC");
    }

    @Override
    public List<NameValueVO> matchScoreDistribution() {
        return queryNameValue("""
                SELECT CASE
                         WHEN total_match_score < 0.3 THEN '0-0.3'
                         WHEN total_match_score < 0.5 THEN '0.3-0.5'
                         WHEN total_match_score < 0.7 THEN '0.5-0.7'
                         ELSE '0.7-1.0'
                       END AS name,
                       COUNT(*) AS value
                FROM raw_applications
                GROUP BY name
                ORDER BY name
                """);
    }

    @Override
    public List<NameValueVO> matchRateByCategory() {
        return queryNameValue("""
                SELECT j.job_category AS name,
                       ROUND(SUM(CASE WHEN a.is_matched = 1 THEN 1 ELSE 0 END) / COUNT(*) * 100, 2) AS value
                FROM raw_applications a
                JOIN raw_jobs j ON a.job_id = j.job_id
                GROUP BY j.job_category
                ORDER BY value DESC
                """);
    }

    private List<NameValueVO> queryNameValue(String sql) {
        return jdbcTemplate.query(sql, (rs, rowNum) -> new NameValueVO(rs.getString("name"), (Number) rs.getObject("value")));
    }
}
