package com.hebei.recruitmentanalysis;

import com.hebei.recruitmentanalysis.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class RecruitmentAnalysisApplication {

    public static void main(String[] args) {
        SpringApplication.run(RecruitmentAnalysisApplication.class, args);
    }
}
