package com.seiyrikon.seiyrikon_security.tables.composite.user_role;

import com.seiyrikon.seiyrikon_security.tables.composite.user_role.id.SeiyrikonSecurityUserRoleId;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;
import java.time.LocalDateTime;

@Entity
@EntityListeners(SeiyrikonSecurityUserRoleListener.class)
@Cacheable
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@Table(name = "user_role",
        indexes = {
                @Index(name = "idx_user_role_role_id", columnList = "role_id")
        })
@Getter
@Setter
@NoArgsConstructor
public class SeiyrikonSecurityUserRole {
    @EmbeddedId
    private SeiyrikonSecurityUserRoleId id;

    @Column(name = "added_by", length = 50)
    private String addedBy;

    @Column(name = "updated_by", length = 50)
    private String updatedBy;

    @Column(name = "added_at")
    private LocalDateTime addedAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public SeiyrikonSecurityUserRole(String userId, String roleId) {
        this.id = new SeiyrikonSecurityUserRoleId();
        this.id.setUserId(userId);
        this.id.setRoleId(roleId);
        this.setAddedAt(LocalDateTime.now());
        this.setAddedBy(userId);
    }
}
