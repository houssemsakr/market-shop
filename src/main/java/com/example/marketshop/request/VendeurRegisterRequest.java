package com.example.marketshop.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
@Data
@NoArgsConstructor
@AllArgsConstructor
public class VendeurRegisterRequest {
    private String campanyName;
    private String fullName;
    private String email;
    private MultipartFile image;
    private LocalDate birthDate;
    private String userName;
    private String password;

}
