package com.jobpilot.jobpilotserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class JobPilotNewServerApplication {

    public static void main(String[] args) {
        if (System.getProperty("DB_PATH") == null && System.getenv("DB_PATH") == null) {
            java.io.File dbFile = new java.io.File("data/jobpilot.db");
            if (dbFile.exists()) {
                System.setProperty("DB_PATH", dbFile.getAbsolutePath());
            } else {
                java.io.File parentDb = new java.io.File("../data/jobpilot.db");
                if (parentDb.exists()) {
                    System.setProperty("DB_PATH", parentDb.getAbsolutePath());
                }
            }
        }
        SpringApplication.run(JobPilotNewServerApplication.class, args);
    }

}
