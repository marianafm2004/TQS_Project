Feature: User Authentication and Management (UI)

  Scenario: Register a new account as an Owner
    Given I navigate to the registration page
    When I fill in the full name "Captain Scout"
    And I enter the email "captain@test.com"
    And I enter the password "Pass1234" and confirm "Pass1234"
    And I select the role "Owner"
    And I click the Create Account button
    Then I should be redirected to the owner dashboard

  Scenario: Login with valid credentials
    Given I navigate to the login page
    When I enter login email "captain@test.com"
    And I enter login password "Pass1234"
    And I click the Sign In button
    Then I should see the success message "Account created successfully"
    And I should be redirected to the owner dashboard

  Scenario: Fail to register with mismatched passwords
    Given I navigate to the registration page
    When I fill in the full name "Bad Password User"
    And I enter the email "fail@test.com"
    And I enter the password "Pass1234" and confirm "WrongPass"
    And I select the role "Renter"
    And I click the Create Account button
    Then I should see an error message saying "Passwords do not match"