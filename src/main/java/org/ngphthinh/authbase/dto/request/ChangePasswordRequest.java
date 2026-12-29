package org.ngphthinh.authbase.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.ngphthinh.authbase.validation.annotation.ValidPassword;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class ChangePasswordRequest {
    @ValidPassword(message = "Old password must be at least 8 characters long, contain at least one uppercase letter, one lowercase letter, one digit, and one special character")
    @NotBlank(message = "Old password must not be blank")
    private String oldPassword;
    @NotBlank(message = "New password must not be blank")
    @ValidPassword(message = "New password must be at least 8 characters long, contain at least one uppercase letter, one lowercase letter, one digit, and one special character")
    private String newPassword;
}
