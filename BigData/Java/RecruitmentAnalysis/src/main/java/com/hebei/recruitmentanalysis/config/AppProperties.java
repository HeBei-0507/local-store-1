package com.hebei.recruitmentanalysis.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String dataDir;
    private Bootstrap bootstrap = new Bootstrap();
    private Bigdata bigdata = new Bigdata();

    @Data
    public static class Bootstrap {
        private boolean enabled = true;
        private boolean forceRefresh = false;
    }

    @Data
    public static class Bigdata {
        private String remoteHost;
        private int remotePort = 22;
        private String remoteUsername;
        private String remotePassword;
        private String remoteWorkDir;
        private String hdfsInputDir;
        private String hdfsCommand = "hdfs";
        private String hiveDatabase;
        private String hiveCommand = "hive";
    }
}
