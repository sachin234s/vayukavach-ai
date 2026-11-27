package com.vayukavach.controller;

import com.vayukavach.dto.DashboardDtos.CityPresetDto;
import com.vayukavach.dto.DashboardDtos.DashboardResponse;
import com.vayukavach.dto.DashboardDtos.LocationSearchResultDto;
import com.vayukavach.service.DashboardService;
import com.vayukavach.service.HouseholdActionService;
import com.vayukavach.service.HouseholdContextService;
import com.vayukavach.service.LocationWeatherService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class DashboardController {

    private final DashboardService dashboardService;
    private final HouseholdActionService actionService;
    private final HouseholdContextService contextService;
    private final LocationWeatherService locationWeatherService;

    public DashboardController(
            DashboardService dashboardService,
            HouseholdActionService actionService,
            HouseholdContextService contextService,
            LocationWeatherService locationWeatherService) {
        this.dashboardService = dashboardService;
        this.actionService = actionService;
        this.contextService = contextService;
        this.locationWeatherService = locationWeatherService;
    }

    @GetMapping("/dashboard")
    public DashboardResponse getDashboard(
            @RequestParam(required = false) String city,
            @RequestParam(required = false, defaultValue = "ALL") String persona,
            @RequestParam(required = false, defaultValue = "false") boolean inversionSpike,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lon,
            @RequestParam(required = false) String locationLabel) {
        return dashboardService.getDashboard(city, persona, inversionSpike, lat, lon, locationLabel);
    }

    @GetMapping("/cities")
    public List<CityPresetDto> getCities() {
        return dashboardService.getCityPresets();
    }

    @GetMapping("/locations/search")
    public List<LocationSearchResultDto> searchLocations(@RequestParam(required = false, defaultValue = "") String q) {
        return locationWeatherService.searchLocations(q);
    }

    @PostMapping("/demo/reset")
    public DashboardResponse resetDemo(@RequestParam(required = false, defaultValue = "DELHI") String city) {
        contextService.getOrCreateDemoHousehold();
        actionService.refreshAiActions(city, "ALL");
        return dashboardService.getDashboard(city, "ALL", false, null, null, null);
    }
}
