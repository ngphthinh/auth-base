package org.ngphthinh.authbase.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class IntrospectRequest {

    @NotBlank(message = "error.accesstoken.required")
    private String accessToken;
}
