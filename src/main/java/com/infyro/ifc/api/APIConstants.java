package com.infyro.ifc.api;

public final class APIConstants {
    private APIConstants() {}

    private static final String API="/ifc";
    private static final String VERSION="/v1";
    private static final String BASE_URL=API+VERSION;


    public static final String AUTH=BASE_URL+"/auth";
    public static final String USER=BASE_URL+"/user";
    public static final String FARM=BASE_URL+"/farm";
    public static final String FIELD=BASE_URL+"/field";
    public static final String CROP_PLANTING=BASE_URL+"/crop-plantings";
    public static final String CROP_TYPE=BASE_URL+"/crop-types";
    public static final String CROP_ACTIVITY=BASE_URL+"/crop-activities";
    public static final String EXPENSE=BASE_URL+"/farms/{farmId}/expenses";
    public static final String HARVEST=BASE_URL+"/crop-plantings/{plantingId}/harvest-records";

    public static final String OVERVIEW=BASE_URL+"/overview";
    public static final String CONTACT=BASE_URL+"/contact";

    public static final String SUMMARY =BASE_URL+"/farms/{farmId}";
    public static final String CALENDAR=BASE_URL+"/calendar";

    public static final class Auth {
        public static final String LOGIN="/login";
        public static final String LOGOUT="/logout";
        public static final String VALIDATE="/validate";
        public static final String SIGNUP="/signup";
        public static final String REFRESH="/refresh";
        public static final String LOGOUT_ALL="/logout-all";
        public static final String FORGOT_PASSWORD="/forgot-password";
        public static final String VERIFY_OTP="/verify-otp";
        public static final String RESET_PASSWORD="/reset-password";
    }
    public static final class Farm {
        public static final String CREATE="/create";
        public static final String VIEW_FARM="/{id}";
        public static final String DELETE="/{id}";
        public static final String OWNED_FARMS="/owned-farms";
        public static final String UPDATE="/{id}";
    }
    public static final class Field {
        public static final String CREATE="/{farmId}/fields";
        public static final String GET_FIELDS_BY_FARM="/farm/{farmId}";
        public static final String GET_FIELD_BY_ID="/{fieldId}";
        public static final String UPDATE="/{fieldId}";
        public static final String DELETE="/{fieldId}";
    }
    public static final class CropType {
        public static final String CREATE="/{farmId}";
        public static final String UPDATE="/{farmId}/{id}";
        public static final String DELETE="/{farmId}/{id}";
        public static final String GET_CROP="/{farmId}/{id}";
        public static final String GET_ALL_CROPS="/{farmId}";
    }
    public static final class CropActivity {
        public static final String BY_PLANTING="/planting/{plantingId}";
        public static final String BY_ID="/{id}";
        public static final String STATUS="/{id}/status";
    }
    public static final class CropPlanting {
        public static final String CREATE="/fields/{fieldId}";
        public static final String GET_BY_FIELD="/fields/{fieldId}";
        public static final String GET_BY_ID="/{id}";
        public static final String UPDATE="/{id}";
        public static final String UPDATE_STATUS="/{id}/status";
        public static final String DELETE="/{id}";
    }

    public static final class Summary {
        public static final String OVERALL_SUMMARY ="/summary";
        public static final String EXPENSE_SUMMARY="/expenses/summary";
        public static final String HARVEST_SUMMARY="/harvests/summary";
        public static final String PLANTING_SUMMARY="/plantings/summary";
    }

    public static final class Calendar {
        public static final String EVENTS="/events";
    }

    public static final class Overview {
        public static final String CARDS="/cards";
        public static final String CROP_PROGRESS="/crop-progress";
        public static final String RECENT_ACTIVITIES="/recent-activities";
        public static final String EXPENSE_BREAKDOWN="/expense-breakdown";
    }
}