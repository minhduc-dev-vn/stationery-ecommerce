package com.bookstore.backend.selenium;

import com.bookstore.backend.dto.UserDTO;
import java.util.Map;
import java.util.UUID;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.springframework.web.client.RestTemplate;

final class BrowserFixture {
  private BrowserFixture() {}

  static WebDriver browser() {
    return new ChromeDriver(
        new ChromeOptions().addArguments("--headless=new", "--window-size=1440,1000"));
  }

  static String newCustomerWithAddress(String password) {
    String email = "selenium-" + UUID.randomUUID() + "@example.test";
    RestTemplate api = new RestTemplate();
    var user =
        api.postForObject(
            "http://localhost:8080/api/user",
            Map.of("fullname", "Khách Selenium", "email", email, "password", password),
            UserDTO.class);
    api.postForLocation(
        "http://localhost:8080/api/address",
        Map.of(
            "userId",
            user.getId(),
            "fullname",
            "Khách Selenium",
            "phone",
            "0900000000",
            "speaddress",
            "1 Đường Mẫu",
            "city",
            "Hà Nội",
            "ward",
            "Phường Hoàn Kiếm"));
    return email;
  }
}
