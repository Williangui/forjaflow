package br.com.forjaflow.shared.i18n;

import java.util.ResourceBundle;

public final class ErrorMessages {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("messages");

    public static final String AMOUNT_CANNOT_BE_NEGATIVE = get("AMOUNT_CANNOT_BE_NEGATIVE");
    public static final String CURRENCY_MISMATCH = get("CURRENCY_MISMATCH");
    public static final String GRAMS_CANNOT_BE_NEGATIVE = get("GRAMS_CANNOT_BE_NEGATIVE");
    public static final String INSUFFICIENT_GRAMS = get("INSUFFICIENT_GRAMS");
    public static final String SETTLEMENT_ID_REQUIRED = get("SETTLEMENT_ID_REQUIRED");
    public static final String SETTLEMENT_AMOUNTS_CANNOT_BE_NEGATIVE = get("SETTLEMENT_AMOUNTS_CANNOT_BE_NEGATIVE");
    public static final String DESCRIPTION_REQUIRED = get("DESCRIPTION_REQUIRED");
    public static final String CURRENCY_MUST_BE_ISO_4217 = get("CURRENCY_MUST_BE_ISO_4217");
    public static final String JWT_SECRET_CONFIGURATION_INVALID = get("JWT_SECRET_CONFIGURATION_INVALID");
    public static final String NON_EMPTY_FILE_REQUIRED = get("NON_EMPTY_FILE_REQUIRED");
    public static final String UPLOADED_FILE_STORE_FAILED = get("UPLOADED_FILE_STORE_FAILED");
    public static final String SHA_256_UNAVAILABLE = get("SHA_256_UNAVAILABLE");
    public static final String STORED_FILE_MISSING = get("STORED_FILE_MISSING");
    public static final String STORED_FILE_READ_FAILED = get("STORED_FILE_READ_FAILED");
    public static final String SLICING_PROJECT_READ_FAILED = get("SLICING_PROJECT_READ_FAILED");
    public static final String SLICING_ASSET_REQUIRED = get("SLICING_ASSET_REQUIRED");
    public static final String FILE_ASSET_NOT_FOUND = get("FILE_ASSET_NOT_FOUND");
    public static final String WEBHOOK_FIELDS_REQUIRED = get("WEBHOOK_FIELDS_REQUIRED");
    public static final String WEBHOOK_NOT_PROCESSING = get("WEBHOOK_NOT_PROCESSING");
    public static final String WEBHOOK_PROCESSING_FAILED = get("WEBHOOK_PROCESSING_FAILED");
    public static final String WEBHOOK_ALREADY_HANDLED = get("WEBHOOK_ALREADY_HANDLED");
    public static final String WEBHOOK_RETRY_ONLY_FAILED = get("WEBHOOK_RETRY_ONLY_FAILED");
    public static final String WEBHOOK_EVENT_NOT_FOUND = get("WEBHOOK_EVENT_NOT_FOUND");
    public static final String WEBHOOK_ORDER_PAYLOAD_INVALID = get("WEBHOOK_ORDER_PAYLOAD_INVALID");
    public static final String WEBHOOK_ORDER_SOURCE_INVALID = get("WEBHOOK_ORDER_SOURCE_INVALID");
    public static final String WEBHOOK_ORDER_ID_REQUIRED = get("WEBHOOK_ORDER_ID_REQUIRED");
    public static final String WEBHOOK_ORDER_ITEMS_REQUIRED = get("WEBHOOK_ORDER_ITEMS_REQUIRED");
    public static final String PERCENTAGE_OUT_OF_RANGE = get("PERCENTAGE_OUT_OF_RANGE");
    public static final String FILAMENT_SLOT_OUT_OF_RANGE = get("FILAMENT_SLOT_OUT_OF_RANGE");
    public static final String FILAMENT_GRAMS_MUST_BE_POSITIVE = get("FILAMENT_GRAMS_MUST_BE_POSITIVE");
    public static final String QUANTITY_MUST_BE_POSITIVE = get("QUANTITY_MUST_BE_POSITIVE");
    public static final String UNIT_PRICE_CANNOT_BE_NEGATIVE = get("UNIT_PRICE_CANNOT_BE_NEGATIVE");
    public static final String PRINTER_NAME_REQUIRED = get("PRINTER_NAME_REQUIRED");
    public static final String PRINTER_AVERAGE_POWER_CANNOT_BE_NEGATIVE = get("PRINTER_AVERAGE_POWER_CANNOT_BE_NEGATIVE");
    public static final String PRINT_MINUTES_MUST_BE_POSITIVE = get("PRINT_MINUTES_MUST_BE_POSITIVE");
    public static final String AMS_SLOT_ALREADY_EXISTS = get("AMS_SLOT_ALREADY_EXISTS");
    public static final String ORDER_STATUS_TRANSITION_INVALID = get("ORDER_STATUS_TRANSITION_INVALID");
    public static final String SLICED_FILAMENT_GRAMS_MUST_BE_POSITIVE = get("SLICED_FILAMENT_GRAMS_MUST_BE_POSITIVE");
    public static final String ESTIMATED_PRINT_MINUTES_MUST_BE_POSITIVE = get("ESTIMATED_PRINT_MINUTES_MUST_BE_POSITIVE");
    public static final String PACKAGING_COST_CANNOT_BE_NEGATIVE = get("PACKAGING_COST_CANNOT_BE_NEGATIVE");
    public static final String MAINTENANCE_TITLE_REQUIRED = get("MAINTENANCE_TITLE_REQUIRED");
    public static final String INTERVAL_MUST_BE_POSITIVE = get("INTERVAL_MUST_BE_POSITIVE");
    public static final String MAINTENANCE_MUST_BE_PENDING = get("MAINTENANCE_MUST_BE_PENDING");
    public static final String DUPLICATE_VARIATION_SKU = get("DUPLICATE_VARIATION_SKU");
    public static final String ASSET_METADATA_REQUIRED = get("ASSET_METADATA_REQUIRED");
    public static final String ASSET_SIZE_CANNOT_BE_NEGATIVE = get("ASSET_SIZE_CANNOT_BE_NEGATIVE");
    public static final String THREE_MF_METADATA_TOO_LARGE = get("THREE_MF_METADATA_TOO_LARGE");
    public static final String THREE_MF_PROJECT_UNREADABLE = get("THREE_MF_PROJECT_UNREADABLE");
    public static final String THREE_MF_METADATA_MISSING = get("THREE_MF_METADATA_MISSING");
    public static final String THREE_MF_METADATA_INVALID = get("THREE_MF_METADATA_INVALID");
    public static final String PRODUCTION_ORDER_NUMBER_REQUIRED = get("PRODUCTION_ORDER_NUMBER_REQUIRED");
    public static final String PRODUCTION_ORDER_MATCH_INVALID = get("PRODUCTION_ORDER_MATCH_INVALID");
    public static final String PRODUCTION_ORDER_CLOSED = get("PRODUCTION_ORDER_CLOSED");
    public static final String PRODUCTION_TRANSITION_INVALID = get("PRODUCTION_TRANSITION_INVALID");
    public static final String ACTUAL_PRINT_MINUTES_MUST_BE_POSITIVE = get("ACTUAL_PRINT_MINUTES_MUST_BE_POSITIVE");
    public static final String SCRAP_GRAMS_MUST_BE_POSITIVE = get("SCRAP_GRAMS_MUST_BE_POSITIVE");
    public static final String SCRAP_REASON_REQUIRED = get("SCRAP_REASON_REQUIRED");
    public static final String MINIMUM_QUANTITY_CANNOT_BE_NEGATIVE = get("MINIMUM_QUANTITY_CANNOT_BE_NEGATIVE");
    public static final String INSUFFICIENT_FINISHED_GOODS = get("INSUFFICIENT_FINISHED_GOODS");
    public static final String SKU_NAME_UNIT_REQUIRED = get("SKU_NAME_UNIT_REQUIRED");
    public static final String INSUFFICIENT_SUPPLY_STOCK = get("INSUFFICIENT_SUPPLY_STOCK");
    public static final String STOCK_CANNOT_EXCEED_INITIAL_GRAMS = get("STOCK_CANNOT_EXCEED_INITIAL_GRAMS");
    public static final String INITIAL_GRAMS_BELOW_CONSUMED_AMOUNT = get("INITIAL_GRAMS_BELOW_CONSUMED_AMOUNT");
    public static final String ADJUSTMENT_DIRECTION_INVALID = get("ADJUSTMENT_DIRECTION_INVALID");
    public static final String ADJUSTMENT_DIRECTION_ONLY = get("ADJUSTMENT_DIRECTION_ONLY");
    public static final String FIELD_REQUIRED = get("FIELD_REQUIRED");
    public static final String FIELD_CANNOT_BE_NEGATIVE = get("FIELD_CANNOT_BE_NEGATIVE");
    public static final String ORDER_SOURCE_REQUIRED = get("ORDER_SOURCE_REQUIRED");
    public static final String MATERIAL_REQUIRED = get("MATERIAL_REQUIRED");
    public static final String GRAMS_REQUIRED = get("GRAMS_REQUIRED");
    public static final String OCCURRENCE_DATE_REQUIRED = get("OCCURRENCE_DATE_REQUIRED");
    public static final String PRODUCT_NOT_FOUND = get("PRODUCT_NOT_FOUND");
    public static final String PRODUCT_VARIATION_NOT_FOUND = get("PRODUCT_VARIATION_NOT_FOUND");
    public static final String PRINTER_NOT_FOUND = get("PRINTER_NOT_FOUND");
    public static final String FILAMENT_SPOOL_NOT_FOUND = get("FILAMENT_SPOOL_NOT_FOUND");
    public static final String FILAMENT_PURCHASE_EXPENSE_DESCRIPTION = get("FILAMENT_PURCHASE_EXPENSE_DESCRIPTION");
    public static final String PRICING_SETTINGS_NOT_FOUND = get("PRICING_SETTINGS_NOT_FOUND");
    public static final String MARKETPLACE_ORDER_NOT_FOUND = get("MARKETPLACE_ORDER_NOT_FOUND");
    public static final String MARKETPLACE_ORDER_ITEM_NOT_FOUND = get("MARKETPLACE_ORDER_ITEM_NOT_FOUND");
    public static final String PRODUCTION_ORDER_NOT_FOUND = get("PRODUCTION_ORDER_NOT_FOUND");
    public static final String MAINTENANCE_TASK_NOT_FOUND = get("MAINTENANCE_TASK_NOT_FOUND");
    public static final String SECONDARY_SUPPLY_NOT_FOUND = get("SECONDARY_SUPPLY_NOT_FOUND");
    public static final String FINISHED_GOODS_STOCK_NOT_FOUND = get("FINISHED_GOODS_STOCK_NOT_FOUND");
    public static final String SALES_CHANNEL_NOT_FOUND = get("SALES_CHANNEL_NOT_FOUND");
    public static final String INVENTORY_ADJUSTMENT_DIRECTION_ONLY = get("INVENTORY_ADJUSTMENT_DIRECTION_ONLY");
    public static final String ASSIGN_PRINTER_BEFORE_PRINT_TIME = get("ASSIGN_PRINTER_BEFORE_PRINT_TIME");
    public static final String STORAGE_KEY_INVALID = get("STORAGE_KEY_INVALID");
    public static final String PRICING_PERCENTAGES_TOO_HIGH = get("PRICING_PERCENTAGES_TOO_HIGH");
    public static final String FINANCE_DATE_RANGE_INVALID = get("FINANCE_DATE_RANGE_INVALID");
    public static final String REQUEST_PARAMETERS_INVALID = get("REQUEST_PARAMETERS_INVALID");
    public static final String REQUEST_BODY_OR_PARAMETERS_INVALID = get("REQUEST_BODY_OR_PARAMETERS_INVALID");
    public static final String REQUEST_CONFLICTS_WITH_EXISTING_DATA = get("REQUEST_CONFLICTS_WITH_EXISTING_DATA");
    public static final String UNEXPECTED_ERROR = get("UNEXPECTED_ERROR");
    public static final String UNHANDLED_API_ERROR = get("UNHANDLED_API_ERROR");

    private ErrorMessages() {
    }

    private static String get(String key) {
        return MESSAGES.getString("error." + key);
    }

    public static String format(String template, Object... arguments) {
        return template.formatted(arguments);
    }
}
