@REQ_KAN-21
Feature: Renter portal (Item details, wishlist and rentals)
  As a renter
  I want to view item details, manage wishlist and track my rentals
  So that I can rent equipment confidently

  @REQ_KAN-21
  Scenario: View item details and reviews
    Given an owner has listed an item "Canon EOS R6"
    When I fetch the item details
    Then I should see the item details
    And I should be able to fetch the item reviews

  @REQ_KAN-125
  Scenario: Add and remove item from wishlist
    Given an owner has listed an item "DJI Mini 4 Pro"
    And I am logged in as a renter
    When I add the item to my wishlist
    Then my wishlist should contain the item
    When I remove the item from my wishlist
    Then my wishlist should not contain the item

  @REQ_KAN-22 @REQ_KAN-25
  Scenario: Create a rental request and see it on My Rentals
    Given an owner has listed an item "GoPro Hero 12"
    And the item is available for the next 3 days
    And I am logged in as a renter
    When I request a rental for the next 3 days
    Then I should see the rental in my renter rentals list
