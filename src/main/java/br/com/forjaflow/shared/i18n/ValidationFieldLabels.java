package br.com.forjaflow.shared.i18n;

import java.util.ResourceBundle;

public final class ValidationFieldLabels {
    private static final ResourceBundle LABELS = ResourceBundle.getBundle("messages");

    public static final String AMOUNT = get("amount");
    public static final String CURRENCY = get("currency");
    public static final String MULTIPLIER = get("multiplier");
    public static final String GRAMS_VALUE = get("gramsValue");
    public static final String SKU = get("sku");
    public static final String PRODUCT_NAME = get("productName");
    public static final String VARIATION_SKU = get("variationSku");
    public static final String VARIATION_NAME = get("variationName");
    public static final String CHANNEL_CODE = get("channelCode");
    public static final String CHANNEL_NAME = get("channelName");
    public static final String FIXED_FEE = get("fixedFee");
    public static final String MARKETPLACE_FEE = get("marketplaceFee");
    public static final String SHIPPING_FEE = get("shippingFee");
    public static final String MINIMUM_QUANTITY = get("minimumQuantity");
    public static final String UNIT_COST = get("unitCost");
    public static final String SPOOL_CODE = get("spoolCode");
    public static final String INITIAL_GRAMS = get("initialGrams");
    public static final String MINIMUM_ALERT_GRAMS = get("minimumAlertGrams");
    public static final String PURCHASE_COST = get("purchaseCost");

    private ValidationFieldLabels() {
    }

    private static String get(String key) {
        return LABELS.getString("label." + key);
    }
}
