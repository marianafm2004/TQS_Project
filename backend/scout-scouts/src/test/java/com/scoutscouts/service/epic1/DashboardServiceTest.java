package com.scoutscouts.service.epic1;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.repository.RentalRepository;
import com.scoutscouts.service.AuthService;
import com.scoutscouts.service.DashboardService;
import com.scoutscouts.service.DashboardService.OwnerDashboard;
import com.scoutscouts.service.DashboardService.RenterDashboard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock private RentalRepository rentalRepo;
    @Mock private ItemRepository itemRepo;
    @Mock private AuthService authService;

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
}