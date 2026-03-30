package com.cydeo.dto.feign;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserDTO {

    private String firstName;
    private String lastName;
    private String userName;
    private String phone;
    private boolean enabled;
    private RoleDTO role;
    private String gender;

}
