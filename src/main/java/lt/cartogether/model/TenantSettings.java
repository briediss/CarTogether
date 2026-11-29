package lt.cartogether.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class TenantSettings {

    @Id
    private Long tenantId;

    private int maxDetourMinutes;

    public TenantSettings() {
    }

    public TenantSettings(Long tenantId, int maxDetourMinutes) {
        this.tenantId = tenantId;
        this.maxDetourMinutes = maxDetourMinutes;
    }
}
