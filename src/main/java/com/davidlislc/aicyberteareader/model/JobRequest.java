package com.davidlislc.aicyberteareader.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "job_request")
@Getter
@Setter
@NoArgsConstructor
public class JobRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Lob
    @Column(name = "file_content", nullable = false, columnDefinition = "longblob")
    private byte[] fileContent;

    @Column(name = "file_content_content_type", nullable = false)
    private String fileContentContentType;

    @Column(name = "score")
    private Integer score;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "file_type", nullable = false)
    private String fileType;

    @Column(name = "request_type", nullable = false)
    private String requestType;

    @Column(name = "priority", nullable = false)
    private String priority;

    @Column(name = "file_name")
    private String fileName;

    @Column(name = "user_id")
    private Long userId;
}
