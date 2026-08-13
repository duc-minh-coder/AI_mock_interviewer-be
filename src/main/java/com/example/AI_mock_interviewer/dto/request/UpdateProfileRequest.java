package com.example.AI_mock_interviewer.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UpdateProfileRequest {
    @Size(min = 2, max = 100, message = "PROFILE_NAME_INVALID")
    String fullname;

    @Size(max = 500, message = "PROFILE_BIO_TOO_LONG")
    String bio;

    @Pattern(regexp = "^(0|\\+84)[0-9]{9,10}$", message = "PHONE_INVALID")
    String phone;

    String address;

    @Pattern(regexp = "^\\d{2}/\\d{2}/\\d{4}$", message = "DATE_OF_BIRTH_INVALID")
    String dateOfBirth;

    String telegramChatId;
}

