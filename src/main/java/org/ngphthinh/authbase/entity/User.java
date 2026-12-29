package org.ngphthinh.authbase.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.ngphthinh.authbase.enums.RoleName;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(name = "uk_users_email", columnNames = "email"))
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class User {
    @Id
    private UUID id;
    @Column(nullable = false)
    private String email;
    @Column(nullable = false)
    private String password;
    private String fullName;

    @Enumerated(EnumType.STRING)
    private RoleName role;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;


}

