package com.autoadda.apis.vehicle.enums;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Checklist options a vehicle can have. The constant name is the code stored in
 * {@code vehicle_feature.feature_code} (a VARCHAR, so adding an option needs no DB change).
 * Options sharing a non-null {@code group} are single-choice: a vehicle can have at most one of them.
 */
public enum VehicleFeatureOption {

    // Interior
    LEATHER_SEATS(VehicleFeatureSection.INTERIOR, "Leather seats", "SEATS"),
    FABRIC_SEATS(VehicleFeatureSection.INTERIOR, "Fabric seats", "SEATS"),
    ALCANTARA_SEATS(VehicleFeatureSection.INTERIOR, "Alcantara seats", "SEATS"),
    HEATED_SEATS(VehicleFeatureSection.INTERIOR, "Heated seats", null),
    VENTILATED_SEATS(VehicleFeatureSection.INTERIOR, "Ventilated seats", null),
    POWER_SEATS(VehicleFeatureSection.INTERIOR, "Power seats", null),
    MEMORY_SEATS(VehicleFeatureSection.INTERIOR, "Memory seats", null),
    MASSAGE_SEATS(VehicleFeatureSection.INTERIOR, "Massage seats", null),
    THIRD_ROW_SEATS(VehicleFeatureSection.INTERIOR, "Third-row seats", null),
    FOLDING_REAR_SEATS(VehicleFeatureSection.INTERIOR, "Folding rear seats", null),
    CLIMATE_CONTROL(VehicleFeatureSection.INTERIOR, "Climate control", null),
    DUAL_ZONE_AC(VehicleFeatureSection.INTERIOR, "Dual-zone AC", null),
    REAR_AC_VENTS(VehicleFeatureSection.INTERIOR, "Rear AC vents", null),
    AMBIENT_LIGHTING(VehicleFeatureSection.INTERIOR, "Ambient lighting", null),
    HEATED_STEERING(VehicleFeatureSection.INTERIOR, "Heated steering wheel", null),
    TOUCHSCREEN(VehicleFeatureSection.INTERIOR, "Touchscreen", null),
    NAVIGATION(VehicleFeatureSection.INTERIOR, "Navigation", null),
    APPLE_CARPLAY(VehicleFeatureSection.INTERIOR, "Apple CarPlay", null),
    ANDROID_AUTO(VehicleFeatureSection.INTERIOR, "Android Auto", null),
    BLUETOOTH(VehicleFeatureSection.INTERIOR, "Bluetooth", null),
    USB_PORTS(VehicleFeatureSection.INTERIOR, "USB ports", null),
    WIRELESS_CHARGING(VehicleFeatureSection.INTERIOR, "Wireless charging", null),
    PREMIUM_SOUND(VehicleFeatureSection.INTERIOR, "Premium sound system", null),
    HEAD_UP_DISPLAY(VehicleFeatureSection.INTERIOR, "Head-up display", null),
    DIGITAL_CLUSTER(VehicleFeatureSection.INTERIOR, "Digital instrument cluster", null),
    REAR_ENTERTAINMENT(VehicleFeatureSection.INTERIOR, "Rear entertainment", null),
    WINDOW_SUNSHADES(VehicleFeatureSection.INTERIOR, "Window sunshades", null),

    // Exterior
    SUNROOF(VehicleFeatureSection.EXTERIOR, "Sunroof", null),
    PANORAMIC_ROOF(VehicleFeatureSection.EXTERIOR, "Panoramic roof", null),
    ROOF_RAILS(VehicleFeatureSection.EXTERIOR, "Roof rails", null),
    ALLOY_WHEELS(VehicleFeatureSection.EXTERIOR, "Alloy wheels", null),
    LED_HEADLIGHTS(VehicleFeatureSection.EXTERIOR, "LED headlights", "HEADLIGHTS"),
    XENON_HEADLIGHTS(VehicleFeatureSection.EXTERIOR, "Xenon headlights", "HEADLIGHTS"),
    HALOGEN_HEADLIGHTS(VehicleFeatureSection.EXTERIOR, "Halogen headlights", "HEADLIGHTS"),
    FOG_LIGHTS(VehicleFeatureSection.EXTERIOR, "Fog lights", null),
    DRL(VehicleFeatureSection.EXTERIOR, "Daytime running lights", null),
    POWER_MIRRORS(VehicleFeatureSection.EXTERIOR, "Power mirrors", null),
    FOLDING_MIRRORS(VehicleFeatureSection.EXTERIOR, "Power-folding mirrors", null),
    TINTED_WINDOWS(VehicleFeatureSection.EXTERIOR, "Tinted windows", null),
    POWER_TAILGATE(VehicleFeatureSection.EXTERIOR, "Power tailgate", null),
    TOW_HITCH(VehicleFeatureSection.EXTERIOR, "Tow hitch", null),
    SIDE_STEPS(VehicleFeatureSection.EXTERIOR, "Side steps", null),
    SPARE_WHEEL(VehicleFeatureSection.EXTERIOR, "Spare wheel", null),

    // Features
    ABS(VehicleFeatureSection.FEATURES, "ABS", null),
    AIRBAGS_FRONT(VehicleFeatureSection.FEATURES, "Front airbags", null),
    AIRBAGS_SIDE(VehicleFeatureSection.FEATURES, "Side airbags", null),
    AIRBAGS_CURTAIN(VehicleFeatureSection.FEATURES, "Curtain airbags", null),
    CRUISE_CONTROL(VehicleFeatureSection.FEATURES, "Cruise control", null),
    ADAPTIVE_CRUISE(VehicleFeatureSection.FEATURES, "Adaptive cruise control", null),
    LANE_ASSIST(VehicleFeatureSection.FEATURES, "Lane keep assist", null),
    BLIND_SPOT(VehicleFeatureSection.FEATURES, "Blind-spot monitoring", null),
    COLLISION_WARNING(VehicleFeatureSection.FEATURES, "Forward collision warning", null),
    AUTO_BRAKING(VehicleFeatureSection.FEATURES, "Automatic emergency braking", null),
    PARKING_SENSORS_FRONT(VehicleFeatureSection.FEATURES, "Front parking sensors", null),
    PARKING_SENSORS_REAR(VehicleFeatureSection.FEATURES, "Rear parking sensors", null),
    REAR_CAMERA(VehicleFeatureSection.FEATURES, "Rear camera", null),
    CAMERA_360(VehicleFeatureSection.FEATURES, "360° camera", null),
    SELF_PARKING(VehicleFeatureSection.FEATURES, "Self-parking", null),
    KEYLESS_ENTRY(VehicleFeatureSection.FEATURES, "Keyless entry", null),
    PUSH_START(VehicleFeatureSection.FEATURES, "Push-button start", null),
    REMOTE_START(VehicleFeatureSection.FEATURES, "Remote start", null),
    TPMS(VehicleFeatureSection.FEATURES, "Tyre pressure monitoring", null),
    HILL_ASSIST(VehicleFeatureSection.FEATURES, "Hill start assist", null),
    ISOFIX(VehicleFeatureSection.FEATURES, "ISOFIX child-seat mounts", null),
    AWD_4WD(VehicleFeatureSection.FEATURES, "AWD / 4WD", null),

    // Modified
    AFTERMARKET_EXHAUST(VehicleFeatureSection.MODIFIED, "Aftermarket exhaust", null),
    ECU_TUNE(VehicleFeatureSection.MODIFIED, "ECU tune", null),
    TURBO_SUPERCHARGER(VehicleFeatureSection.MODIFIED, "Turbo / supercharger", null),
    AIR_INTAKE(VehicleFeatureSection.MODIFIED, "Performance air intake", null),
    LOWERED_SUSPENSION(VehicleFeatureSection.MODIFIED, "Lowered suspension", null),
    LIFTED_SUSPENSION(VehicleFeatureSection.MODIFIED, "Lifted suspension", null),
    AFTERMARKET_WHEELS(VehicleFeatureSection.MODIFIED, "Aftermarket wheels", null),
    BODY_KIT(VehicleFeatureSection.MODIFIED, "Body kit", null),
    SPOILER(VehicleFeatureSection.MODIFIED, "Spoiler", null),
    WRAP_OR_RESPRAY(VehicleFeatureSection.MODIFIED, "Wrap or respray", null),
    PPF(VehicleFeatureSection.MODIFIED, "Paint protection film", null),
    AFTERMARKET_LIGHTS(VehicleFeatureSection.MODIFIED, "Aftermarket lights", null),
    AFTERMARKET_AUDIO(VehicleFeatureSection.MODIFIED, "Aftermarket audio", null),
    CUSTOM_INTERIOR(VehicleFeatureSection.MODIFIED, "Custom interior", null),
    WINDOW_TINT_UPGRADE(VehicleFeatureSection.MODIFIED, "Window tint upgrade", null),
    CNG_LPG_CONVERSION(VehicleFeatureSection.MODIFIED, "CNG / LPG conversion", null);

    private static final Map<String, VehicleFeatureOption> BY_CODE = Arrays.stream(values())
            .collect(Collectors.toMap(Enum::name, Function.identity()));

    private final VehicleFeatureSection section;
    private final String label;
    private final String group;

    VehicleFeatureOption(VehicleFeatureSection section, String label, String group) {
        this.section = section;
        this.label = label;
        this.group = group;
    }

    public VehicleFeatureSection getSection() {
        return section;
    }

    public String getLabel() {
        return label;
    }

    public String getGroup() {
        return group;
    }

    public static Optional<VehicleFeatureOption> fromCode(String code) {
        return code == null ? Optional.empty() : Optional.ofNullable(BY_CODE.get(code.trim().toUpperCase()));
    }
}
