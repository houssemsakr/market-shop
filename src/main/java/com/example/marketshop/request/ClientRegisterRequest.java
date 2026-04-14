package com.example.marketshop.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClientRegisterRequest {
    private MultipartFile image;
    private String fullName;
    private String email;
    private LocalDate birthDate;
    private String userName;
    private String password;

}
