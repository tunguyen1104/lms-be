package com.project.lms.modules.file.domain;

import com.project.lms.modules.user.domain.User;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileManagement {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(unique = true)
    private String name;
    private String contentType;
    private long size;
    private String checksum;
    private String path;
    private String url;

    @ManyToOne
    @JoinColumn(name = "uploaded_by_user_id")
    User uploadedBy;
}
