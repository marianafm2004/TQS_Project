package com.scoutscouts.service.epic1;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.repository.RentalRepository;
import com.scoutscouts.service.AuthService;
import com.scoutscouts.service.DashboardService;
import com.scoutscouts.service.DashboardService.OwnerDashboard;
import com.scoutscouts.service.DashboardService.RenterDashboard;
import com.scoutscouts.service.RentalService;
import com.scoutscouts.web.dto.AdminDtos.AdminStats;
import com.scoutscouts.web.dto.AdminDtos.ItemRentalsHistory;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.model.Item;
import com.scoutscouts.model.RentalStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;


import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DashboardServiceTest {

    @Mock private RentalRepository rentalRepo;
    @Mock private ItemRepository itemRepo;
    @Mock private AppUserRepository userRepo;
    @Mock private AuthService authService;
    @Mock private RentalService rentalService;

    @InjectMocks private DashboardService dashboardService;

    private AppUser renter;
    private AppUser owner;

    @BeforeEach
    void setUp() {
        renter = new AppUser();
        renter.setId(1L);
        renter.setRole(UserRole.RENTER);

        owner = new AppUser();
        owner.setId(2L);
        owner.setRole(UserRole.OWNER);
    }

    @Test
    void getRenterDashboard_ShouldReturnEmptyLists_WhenNoRentalsExist() {
        when(authService.getUserOrThrow(1L)).thenReturn(renter);

        RenterDashboard result = dashboardService.getRenterDashboard(1L);

        assertThat(result).isNotNull();
        assertThat(result.pending()).isEmpty();
        assertThat(result.active()).isEmpty();
        assertThat(result.completed()).isEmpty();
        
        verify(authService).getUserOrThrow(1L);
    }

    @Test
    void getOwnerDashboard_ShouldReturnDashboardData() {
        when(authService.getUserOrThrow(2L)).thenReturn(owner);

        OwnerDashboard result = dashboardService.getOwnerDashboard(2L);

        assertThat(result).isNotNull();
        assertThat(result.pendingRequests()).isEmpty();
        assertThat(result.activeRentals()).isEmpty();
        
        verify(authService).getUserOrThrow(2L);
    }


    @Test
    void getOwnerDashboard_ShouldWork_EvenIfCalledByRenter() {
        when(authService.getUserOrThrow(1L)).thenReturn(renter);
        
        var result = dashboardService.getOwnerDashboard(1L);
        
        assertThat(result).isNotNull();
    }


    @Test
    void getAdminStats_ShouldCalculateAllMetricsCorrectly() {
        when(authService.getUserOrThrow(1L)).thenReturn(new AppUser());
        when(userRepo.count()).thenReturn(100L);
        when(userRepo.countByRole(UserRole.OWNER)).thenReturn(20L);
        when(itemRepo.count()).thenReturn(50L);
        when(rentalRepo.count()).thenReturn(200L);
        when(rentalRepo.countByStatus(RentalStatus.COMPLETED)).thenReturn(50L);
        when(rentalRepo.countByStatus(RentalStatus.ACTIVE)).thenReturn(10L);
        when(rentalRepo.countByStatus(RentalStatus.DISPUTED)).thenReturn(5L);

        AppUser u1 = new AppUser(); u1.setAvgRating(BigDecimal.valueOf(5.0));
        AppUser u2 = new AppUser(); u2.setAvgRating(BigDecimal.valueOf(3.0));
        AppUser u3 = new AppUser(); u3.setAvgRating(BigDecimal.ZERO); 
        
        when(userRepo.findAll()).thenReturn(List.of(u1, u2, u3));

        when(rentalRepo.sumTotalPriceByStatus(RentalStatus.COMPLETED))
            .thenReturn(BigDecimal.valueOf(1000.00));

        AdminStats stats = dashboardService.getAdminStats(1L);

        assertThat(stats.totalUsers()).isEqualTo(100L);
        assertThat(stats.totalOwners()).isEqualTo(20L);
        assertThat(stats.totalItems()).isEqualTo(50L);
        assertThat(stats.totalRentals()).isEqualTo(200L);
        assertThat(stats.completedRentals()).isEqualTo(50L);
        assertThat(stats.avgRatingPlatform()).isEqualByComparingTo("4.00");
        assertThat(stats.totalRevenueSimulated()).isEqualByComparingTo("100.00");
    }

    @Test
    void getAdminStats_ShouldHandleNullRevenue_Gracefully() {
        when(authService.getUserOrThrow(1L)).thenReturn(new AppUser());
        when(rentalRepo.sumTotalPriceByStatus(RentalStatus.COMPLETED)).thenReturn(null);
        when(userRepo.findAll()).thenReturn(Collections.emptyList());

        AdminStats stats = dashboardService.getAdminStats(1L);

        assertThat(stats.totalRevenueSimulated()).isEqualByComparingTo("0.00");
    }

    @Test
    void getItemRentalHistory_ShouldReturnCorrectData() {
        Long itemId = 55L;
        Item item = new Item();
        item.setId(itemId);
        item.setName("Tenda Deluxe");
        item.setAvgRating(BigDecimal.valueOf(4.5));
        
        AppUser itemOwner = new AppUser();
        itemOwner.setFullName("Dono Teste");
        itemOwner.setEmail("dono@test.com");
        item.setOwner(itemOwner);

        when(itemRepo.findById(itemId)).thenReturn(Optional.of(item));
        when(rentalService.getAllRentalsByItem(itemId)).thenReturn(Collections.emptyList());

        ItemRentalsHistory history = dashboardService.getItemRentalHistory(itemId);

        assertThat(history.itemId()).isEqualTo(itemId);
        assertThat(history.itemName()).isEqualTo("Tenda Deluxe");
        assertThat(history.ownerName()).isEqualTo("Dono Teste");
        assertThat(history.ownerEmail()).isEqualTo("dono@test.com");
        assertThat(history.itemAvgRating()).isEqualTo(BigDecimal.valueOf(4.5));
        assertThat(history.rentals()).isEmpty();
    }
}