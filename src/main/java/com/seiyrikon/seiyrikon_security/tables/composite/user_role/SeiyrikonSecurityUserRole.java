package com.seiyrikon.seiyrikon_security.tables.composite.user_role;

import com.seiyrikon.seiyrikon_security.tables.composite.user_role.id.SeiyrikonSecurityUserRoleId;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_role")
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
    }
}
