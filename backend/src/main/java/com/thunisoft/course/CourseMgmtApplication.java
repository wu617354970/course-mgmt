package com.thunisoft.course;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.thunisoft.course.mapper")
public class CourseMgmtApplication {
    public static void main(String[] args) {
        SpringApplication.run(CourseMgmtApplication.class, args);
    }
}
