package com.seiyrikon.seiyrikon_security.tables;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

import java.time.LocalDateTime;

@Entity
@Cacheable
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@Table(name = "role")
@NoArgsConstructor
@Getter
@Setter
public class SeiyrikonSecurityRole {

    @Id
    @Column(name = "id", length = 25)
    private String id;

    @Column(name = "name", nullable = false, unique = true, length = 25)
    private String name;

    @Column(name = "added_by", length = 50)
    private String addedBy;

    @Column(name = "updated_by", length = 50)
    private String updatedBy;

    @Column(name = "added_at")
    private LocalDateTime addedAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
