package com.bookstore.backend.selenium;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class CartSeleniumTest {

  private WebDriver driver;
  private WebDriverWait wait;

  private static final String BASE_URL = "http://localhost:5173";
  private static final String BOOK_DETAIL_URL = BASE_URL + "/book/tam-ly-hoc-cho-lua-tuoi-30";

  private static String customerEmail;
  private static final String PASSWORD = "LocalDemo-T01!";

  @BeforeAll
  static void createCustomer() {
    customerEmail = BrowserFixture.newCustomerWithAddress(PASSWORD);
  }

  @BeforeEach
  void setUp() {
    driver = BrowserFixture.browser();
    wait = new WebDriverWait(driver, Duration.ofSeconds(15));
  }

  @AfterEach
  void tearDown() {
    if (driver != null) driver.quit();
  }

  // ================== HELPER ==================

  private void login() {
    driver.get(BASE_URL + "/login");

    wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("email")))
        .sendKeys(customerEmail);
    driver.findElement(By.name("password")).sendKeys(PASSWORD);

    WebElement loginButton =
        wait.until(
            ExpectedConditions.elementToBeClickable(
                By.xpath("//button[contains(text(),'Đăng nhập')]")));
    loginButton.click();

    wait.until(ExpectedConditions.not(ExpectedConditions.urlContains("/login")));
  }

  private void addBookToCart() {
    driver.get(BOOK_DETAIL_URL);

    wait.until(
            ExpectedConditions.elementToBeClickable(
                By.cssSelector("[data-testid='btn-add-to-cart']")))
        .click();

    wait.until(
        ExpectedConditions.textToBePresentInElementLocated(
            By.cssSelector("[data-testid='cart'] small"), "1"));
  }

  private WebElement getCartItem() {
    driver.get(BASE_URL + "/cart");
    // chờ item xuất hiện
    return wait.until(
        driver -> {
          List<WebElement> items =
              driver.findElements(By.cssSelector("[data-testid='btn-remove']"));
          return items.isEmpty() ? null : items.get(0);
        });
  }

  // ================== TEST CASES ==================

  @Test
  @Order(1)
  @DisplayName("TC_CART_001 - Thêm sản phẩm vào giỏ")
  void TC_CART_001_addItemToCart() {
    login();
    addBookToCart();

    WebElement cartItem = getCartItem();
    assertTrue(cartItem.isDisplayed());
  }
}
