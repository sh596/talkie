package com.windnsoft.smartwalkietalkie.Common;

import static com.windnsoft.smartwalkietalkie.Common.VWorldApi.parseRoadAddress;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;

import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.Http.HttpRequest;
import com.windnsoft.smartwalkietalkie.Http.HttpRequestParams;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class LocationSpeed implements LocationListener {
    public interface OnChangeSpeedListener {
        void onChangeSpeed(int speed);
    }

    OnChangeSpeedListener listener;
    LocationManager locationManager;
    boolean flagRunning = false;
    int minTime = 1000;
    int minDistance = 0;
    Location lastLocation;
    int speed;

    public static LocationSpeed instance;

    public static LocationSpeed getInstance() {
        if (instance == null)
            instance = new LocationSpeed();
        return instance;
    }

    private LocationSpeed() {
        locationManager = (LocationManager) BaseApplication.getApplication().getApplicationContext().getSystemService(Context.LOCATION_SERVICE);
    }


    public void setOnChangeSpeedListener(OnChangeSpeedListener listener) {
        this.listener = listener;
    }

    public OnChangeSpeedListener getOnChangeSpeedListener() {
        return listener;
    }

    public void start() {
        if (locationManager == null)
            locationManager = (LocationManager) BaseApplication.getApplication().getApplicationContext().getSystemService(Context.LOCATION_SERVICE);
        locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, minTime, minDistance, this);
        flagRunning = true;
    }

    public void stop() {
        if (locationManager != null) {
            locationManager.removeUpdates(this);
        }
        flagRunning = false;
    }

    public boolean isRunning() {
        return flagRunning;
    }

    @Override
    public void onLocationChanged(Location location) {
        float currentSpeed = 0f;
        // GPS가 제공하는 속도 정보 우선 사용
        if (location.hasSpeed()) {
            currentSpeed = location.getSpeed();
        } else {
            // 속도 정보가 없으면 직접 계산
            if (lastLocation != null) {
                float dist = lastLocation.distanceTo(location);
                long timeDelta = location.getTime() - lastLocation.getTime();
                if (timeDelta > 0) {
                    currentSpeed = dist / (timeDelta / 1000f);
                }
            }
        }

        // GPS 드리프트(오차)로 인한 미세한 움직임 무시 (0.5m/s ≈ 1.8km/h 미만은 0으로 처리)
        if (currentSpeed < 0.5f) {
            currentSpeed = 0f;
        }

        speed = Math.round(transKilometersPerHour(currentSpeed));
        setLastLocation(location);

        if (listener != null)
            listener.onChangeSpeed(speed);

    }

    @Override
    public void onStatusChanged(String provider, int status, Bundle extras) {
    }

    @Override
    public void onProviderEnabled(String provider) {
    }

    @Override
    public void onProviderDisabled(String provider) {
    }

    public static float transKilometersPerHour(float speed) {
        return speed * 3.6f;
    }

    void setLastLocation(Location lastLocation) {
        this.lastLocation = lastLocation;
    }

    public Location getLastLocation() {
        return lastLocation;
    }

    public int getSpeed() {
        return speed;
    }
    public interface AddressCallback {
        void onResult(String address);
    }
    public String getAddress(){
        return getRoadAddressSync();
    }

    public String getRoadAddressSync() {
        String addressStr = "";

        if (lastLocation == null) {
            lastLocation = getLastBestLocation();
            if (lastLocation == null) return addressStr;
        }


        String url = "https://api.vworld.kr/req/address"
                + "?service=address"
                + "&request=getAddress"
                + "&version=2.0"
                + "&format=json"
                + "&crs=epsg:4326"
                + "&type=both"
                + "&point=" + lastLocation.getLongitude() + "," + lastLocation.getLatitude()
                + "&key="+ "25069F7E-38F7-321F-ABFF-F0ED0C06858C";

        try {
            HttpRequest req = HttpRequest.get(url);
            int code = req.code();
            if (code == 200) {
                String result = parseRoadAddress(req.body());
                if(result != null){
                    return result;
                }
                return getAddressFromAndroidGeocoder();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return getAddressFromAndroidGeocoder();
    }


    private String getAddressFromAndroidGeocoder() {
        String addressStr = "";
        try {
            if (lastLocation == null) {
                lastLocation = getLastBestLocation();
                if (lastLocation == null) return addressStr;
            }
            WsLog.w("lat:" + lastLocation.getLatitude() + "lng:" + lastLocation.getLongitude());
            Geocoder gcd = new Geocoder(BaseApplication.getApplication().getBaseContext(), Locale.getDefault());
            List<Address> addresses;
            addresses = gcd.getFromLocation(lastLocation.getLatitude(), lastLocation.getLongitude(), 2);
            if (addresses != null && addresses.size() > 0) {
                int i = addresses.size() - 1;
                Address address;
                while (i >= 0) {
                    address = addresses.get(i);
                    if (address.getAddressLine(0) != null && !address.getAddressLine(0).isEmpty()) {
                        addressStr = address.getAddressLine(0).replace(address.getCountryName(), "").trim();
                    } else {
                        if (address.getAdminArea() != null)
                            addressStr += address.getAdminArea();
                        if (address.getLocality() != null && !address.getLocality().equals(address.getAdminArea()))
                            addressStr += " " + address.getLocality();
                        if (address.getThoroughfare() != null && !address.getThoroughfare().equals(address.getLocality()))
                            addressStr += " " + address.getThoroughfare();
                        if (address.getFeatureName() != null && !address.getFeatureName().equals(address.getThoroughfare()))
                            addressStr += " " + address.getFeatureName();
                    }
                    if (i > 0 && addressStr.length() < 10) {
                        i--;
                        continue;
                    } else break;
                }
                for (Address a : addresses) {
                    WsLog.w("address:" + a.toString());
                }
            }

            WsLog.w("--- choosed address:" + addressStr);
        } catch (IOException e) {
            e.printStackTrace();
        }
        return addressStr;
    }



    public Location getLastBestLocation() {
        Location locationGPS = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        Location locationNet = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);

        long GPSLocationTime = 0;
        if (null != locationGPS) {
            GPSLocationTime = locationGPS.getTime();
        }

        long NetLocationTime = 0;

        if (null != locationNet) {
            NetLocationTime = locationNet.getTime();
        }

        if (0 < GPSLocationTime - NetLocationTime) {
            return locationGPS;
        } else {
            return locationNet;
        }
    }
}
