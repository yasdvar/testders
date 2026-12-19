package az.iktex.organization.structure.testders.entity;

import az.iktex.organization.structure.testders.entity.converter.RoleConverter;
import az.iktex.organization.structure.testders.enums.Role;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;


import java.time.Instant;

@Entity
@Table(name="accounts",uniqueConstraints = {
        @UniqueConstraint(name = "uk_account_username", columnNames = "username"),
        @UniqueConstraint(name = "uk_account_email", columnNames = "email")})
@Getter
@Setter
@AllArgsConstructor

@NoArgsConstructor
public class Account {

    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Id
    private Long id;

    @Column(name ="role_id",nullable = false)
    @Convert(converter = RoleConverter.class)
    private Role role;

    @Column(name = "enabled",nullable = false)
    private boolean enabled=true;

    // Bonus (+5): ardıcıl uğursuz login sayğacı və bloklanma vaxtı
    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts = 0;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "username",nullable = false,length = 50)
    private String username;

    @Column(name = "email",nullable = false,length = 100)
    private String email;

    @Column(name = "password",nullable = false,length = 100)
    private String password;

    @Column(name = "password_changed_at",nullable = true)
    private Instant passwordChangedAt;
    @Column(name = "created_at",nullable = false,updatable = false)
    @CreationTimestamp
    private Instant createdAt;

    public boolean isLocked(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

}
