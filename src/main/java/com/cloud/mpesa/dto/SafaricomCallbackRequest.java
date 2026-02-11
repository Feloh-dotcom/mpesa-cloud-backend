package com.cloud.mpesa.dto;

public class SafaricomCallbackRequest {

    private Body Body;

    public SafaricomCallbackRequest() {}

    public Body getBody() {
        return Body;
    }

    public void setBody(Body Body) {
        this.Body = Body;
    }

    public static class Body {
        private StkCallback stkCallback;

        public Body() {}

        public StkCallback getStkCallback() {
            return stkCallback;
        }

        public void setStkCallback(StkCallback stkCallback) {
            this.stkCallback = stkCallback;
        }
    }

    public static class StkCallback {
        private String MerchantRequestID;
        private String CheckoutRequestID;
        private Integer ResultCode;
        private String ResultDesc;
        private CallbackMetadata CallbackMetadata;

        public StkCallback() {}

        public String getMerchantRequestID() {
            return MerchantRequestID;
        }

        public void setMerchantRequestID(String MerchantRequestID) {
            this.MerchantRequestID = MerchantRequestID;
        }

        public String getCheckoutRequestID() {
            return CheckoutRequestID;
        }

        public void setCheckoutRequestID(String CheckoutRequestID) {
            this.CheckoutRequestID = CheckoutRequestID;
        }

        public Integer getResultCode() {
            return ResultCode;
        }

        public void setResultCode(Integer ResultCode) {
            this.ResultCode = ResultCode;
        }

        public String getResultDesc() {
            return ResultDesc;
        }

        public void setResultDesc(String ResultDesc) {
            this.ResultDesc = ResultDesc;
        }

        public CallbackMetadata getCallbackMetadata() {
            return CallbackMetadata;
        }

        public void setCallbackMetadata(CallbackMetadata CallbackMetadata) {
            this.CallbackMetadata = CallbackMetadata;
        }
    }

    public static class CallbackMetadata {
        private java.util.List<Item> Item;

        public CallbackMetadata() {}

        public java.util.List<Item> getItem() {
            return Item;
        }

        public void setItem(java.util.List<Item> Item) {
            this.Item = Item;
        }
    }

    public static class Item {
        private String Name;
        private Object Value;

        public Item() {}

        public String getName() {
            return Name;
        }

        public void setName(String Name) {
            this.Name = Name;
        }

        public Object getValue() {
            return Value;
        }

        public void setValue(Object Value) {
            this.Value = Value;
        }
    }
}
