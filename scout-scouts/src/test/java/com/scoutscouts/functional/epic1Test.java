package com.scoutscouts.functional;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.LoadState;

import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.junit.jupiter.api.Assertions.*;

public class epic1Test {
    
    private Playwright playwright;
    private Browser browser;
    private BrowserContext context;
    private Page page;
    
    private static final String BASE_URL = "http://localhost:3000";

    @Before
    public void setup() {
        playwright = Playwright.create();
        
        // Chromium com browser visível
        browser = playwright.chromium().launch(new BrowserType.LaunchOptions()
            .setHeadless(false)  // MUDA PARA true EM CI/CD
            .setSlowMo(500));    // Para ver melhor
        
        context = browser.newContext(new Browser.NewContextOptions()
            .setViewportSize(1920, 1080));
        
        page = context.newPage();
        
        // Logs para debug
        page.onConsoleMessage(msg -> System.out.println("CONSOLE: " + msg.text()));
    }

    @After
    public void tearDown() {
        // Espera para ver o resultado
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        
        if (page != null) page.close();
        if (context != null) context.close();
        if (browser != null) browser.close();
        if (playwright != null) playwright.close();
    }

    @Given("I open the browser")
    public void i_open_the_browser() {
        System.out.println("Browser opened");
    }

    @Given("I navigate to the registration page")
    public void navigate_registration() {
        System.out.println("Navigating to registration page...");
        page.navigate(BASE_URL + "/auth/registration");
        page.waitForLoadState(LoadState.NETWORKIDLE);
        page.waitForTimeout(2000);
        
        // Debug
        System.out.println("Current URL: " + page.url());
        System.out.println("Page title: " + page.title());
        
    }

    @Given("I navigate to the login page")
    public void navigate_login() {
        System.out.println("Navigating to login page...");
        page.navigate(BASE_URL + "/auth/login");
        page.waitForLoadState(LoadState.NETWORKIDLE);
        page.waitForTimeout(2000);
        
        System.out.println("Current URL: " + page.url());
    }

    @When("I fill in the full name {string}")
    public void fill_fullname(String name) {
        System.out.println("Filling full name: " + name);
        
        // Usa selector mais flexível
        page.waitForSelector("input[name='fullName'], input[placeholder*='name'], input[placeholder*='Name']", 
            new Page.WaitForSelectorOptions().setTimeout(10000));
        
        page.fill("input[name='fullName']", name);
        page.waitForTimeout(500);
        
    }

    @When("I enter the email {string}")
    public void enter_email(String email) {
        System.out.println("Filling email: " + email);
        
        page.waitForSelector("input[name='email'], input[type='email']", 
            new Page.WaitForSelectorOptions().setTimeout(5000));
        
        page.fill("input[name='email']", email);
        page.waitForTimeout(500);
        
    }

    @When("I enter the password {string} and confirm {string}")
    public void enter_passwords(String pass, String confirm) {
        System.out.println("Filling passwords...");
        
        // Password
        page.waitForSelector("input[name='password']", 
            new Page.WaitForSelectorOptions().setTimeout(5000));
        page.fill("input[name='password']", pass);
        
        // Confirm password
        page.waitForSelector("input[name='confirmPassword']", 
            new Page.WaitForSelectorOptions().setTimeout(5000));
        page.fill("input[name='confirmPassword']", confirm);
        
        page.waitForTimeout(500);
    }

    @When("I select the role {string}")
    public void select_role(String roleName) {
        System.out.println("Selecting role: " + roleName);
        
        // Tenta encontrar botão do role
        // Primeiro espera pelo seletor de roles
        page.waitForSelector("button:has-text('" + roleName + "'), div:has-text('" + roleName + "') button, [role='button']:has-text('" + roleName + "')", 
            new Page.WaitForSelectorOptions().setTimeout(10000));
        
        // Clica no botão
        page.click("button:has-text('" + roleName + "')");
        
        page.waitForTimeout(1000);
        
        System.out.println("Role selected: " + roleName);
    }

    @When("I click the Create Account button")
    public void click_create_account() {
        System.out.println("Clicking Create Account button...");
        
        
        // Encontra e clica no botão de submit
        page.waitForSelector("button[type='submit'], button:has-text('Create Account'), button:has-text('Create')", 
            new Page.WaitForSelectorOptions().setTimeout(10000));
        
        page.click("button[type='submit']");
        
        // Espera pela resposta
        page.waitForTimeout(3000);
        
        
        System.out.println("Submit button clicked");
    }

    @When("I enter login email {string}")
    public void enter_login_email(String email) {
        System.out.println("Filling login email: " + email);
        
        page.waitForSelector("input[name='email'], input[type='email']", 
            new Page.WaitForSelectorOptions().setTimeout(10000));
        
        page.fill("input[name='email']", email);
        page.waitForTimeout(500);
    }

    @When("I enter login password {string}")
    public void enter_login_pass(String pass) {
        System.out.println("Filling login password");
        
        page.waitForSelector("input[name='password'], input[type='password']", 
            new Page.WaitForSelectorOptions().setTimeout(5000));
        
        page.fill("input[name='password']", pass);
        page.waitForTimeout(500);
    }

    @When("I click the Sign In button")
    public void click_signin() {
        System.out.println("Clicking Sign In button");
        
        page.waitForSelector("button[type='submit'], button:has-text('Sign In'), button:has-text('Login')", 
            new Page.WaitForSelectorOptions().setTimeout(10000));
        
        page.click("button[type='submit']");
        page.waitForTimeout(3000);
        
    }

    @Then("I should be redirected to the owner dashboard")
    public void check_dashboard_redirect() {
        System.out.println("Checking dashboard redirect...");
        
        // Espera pelo redirecionamento (sai da página de auth)
        page.waitForURL(url -> !url.contains("/auth/"), 
            new Page.WaitForURLOptions().setTimeout(15000));
        
        String finalUrl = page.url();
        System.out.println("Redirected to: " + finalUrl);
        
        // Verifica se foi para dashboard ou rentals
        assertTrue(finalUrl.contains("/dashboard") || finalUrl.contains("/rentals"),
            "Expected /dashboard or /rentals but got: " + finalUrl);
        
        
        System.out.println("✓ Dashboard reached successfully");
    }

    @Then("I should see the success message {string}")
    public void check_success_msg(String msg) {
        System.out.println("Checking for success message: " + msg);
        
        // Espera pela mensagem de sucesso
        page.waitForSelector("div[role='status'], .alert-success, .success-message, div:has-text('" + msg + "')", 
            new Page.WaitForSelectorOptions().setTimeout(10000));
        
        // Verifica se a mensagem está na página
        String pageContent = page.content();
        assertTrue(pageContent.contains(msg),
            "Expected success message: '" + msg + "' not found. Page content:\n" + 
            pageContent.substring(0, Math.min(500, pageContent.length())));
        
        System.out.println("✓ Success message found: " + msg);
    }

    @Then("I should see an error message saying {string}")
    public void check_error_msg(String errorMsg) {
        System.out.println("Checking for error message: " + errorMsg);
        
        // Espera um pouco para o erro aparecer
        page.waitForTimeout(2000);
        
        // Procura o erro na página
        String pageContent = page.content();
        boolean found = pageContent.contains(errorMsg);
        
        if (!found) {
            System.out.println("Page content (first 1000 chars):\n" + 
                pageContent.substring(0, Math.min(1000, pageContent.length())));
        }
        
        assertTrue(found, "Expected error message: '" + errorMsg + "' not found");
        
        System.out.println("✓ Error message found: " + errorMsg);
    }
}