package com.example.AI_mock_interviewer.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.List;
import java.util.Set;

@Entity
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Roles {
    @Id
    @EqualsAndHashCode.Include
    String code; // USER, ADMIN, SELLER, ...

    //user
    @OneToMany(mappedBy = "userRole")
    List<Users> userRoles;
}
