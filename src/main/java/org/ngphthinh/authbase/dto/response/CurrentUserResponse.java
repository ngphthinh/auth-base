package org.ngphthinh.authbase.dto.response;

import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.ngphthinh.authbase.enums.RoleName;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CurrentUserResponse {
    private UUID id;
    private String email;
    private String fullName;
    private RoleName role;
}
