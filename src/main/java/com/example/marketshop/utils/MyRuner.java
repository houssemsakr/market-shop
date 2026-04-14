package com.example.marketshop.utils;


import com.example.marketshop.request.RegisterRequest;
import com.example.marketshop.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor

public class MyRuner implements CommandLineRunner {
    @Autowired
    private UserService userService;


    public void run(String... args) throws Exception {
        RegisterRequest user=new RegisterRequest();
        user.setUserName("housem");
        user.setEmail("houssem@gmail.com");
        user.setPassword("0000");
        userService.createAdmin(user);
    }

}
