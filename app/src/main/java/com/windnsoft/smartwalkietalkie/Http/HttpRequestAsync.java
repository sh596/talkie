package com.windnsoft.smartwalkietalkie.Http;

import android.app.Dialog;
import android.content.Context;
import android.net.Uri;
import android.os.AsyncTask;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;



import com.windnsoft.smartwalkietalkie.General.CreateProgressDialog;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.General.WsNameValuePair;

import java.io.File;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class HttpRequestAsync {
    public final static String TAG = "HttpRequestAsync";

    
    public interface OnCompleteListener {
        void onSuccess(String result);

        void onFail(String result);

        void onError(int code, String result);
    }

    public static void post(@NonNull final String url, @Nullable final OnCompleteListener listener) {
        post(HttpRequestParams.getInstance().setUrl(Uri.parse(url)), listener);
    }

    public static void post(@NonNull final HttpRequestParams reqParam, @Nullable final OnCompleteListener listener) {
        new AsyncTask<HttpRequestParams, Long, String>() {
            int code;

            @Override
            protected String doInBackground(HttpRequestParams... params) {
                String response;

                WsLog.d(reqParam.getUrl().toString());
                try {
                    HttpRequest request = HttpRequest.post(reqParam.getUrl().toString());
                    if (reqParam != null && reqParam.getParams() != null) {
                        request.form(reqParam.getParamsAsMap());
                    }
                    response = request.body();
                    code = request.code();
                } catch (HttpRequest.HttpRequestException exception) {
                    code = ResponseCodes.CodeHttpError;
                    return null;
                }

                return response;
            }

            protected void onPostExecute(String response) {
                WsLog.d("code:" + code + " /// response:" + response);

                if (listener != null) {
                    switch (code) {
                        case ResponseCodes.CodeHttpOk:
                            listener.onSuccess(response);
                            break;
                        case ResponseCodes.CodeHttpError:
                            listener.onFail(response);
                            break;
                        default:
                            listener.onError(code, response);
                            break;
                    }
                }
            }
        }.execute(reqParam);
    }

    public static void excute(@NonNull HttpRequestParams param, @Nullable OnCompleteListener listener) {
        if (param.getMethods() == HttpRequestParams.Methods.Post) {
            post(param, listener);
        } else if (param.getMethods() == HttpRequestParams.Methods.Get) {
            get(param, listener);
        }
    }

    public static void multipart(@NonNull final HttpRequestParams reqParam, @Nullable final OnCompleteListener listener, final Context context) {
        new AsyncTask<HttpRequestParams, Long, String>() {
            int code;
            Dialog dialog;

            @Override
            protected void onPreExecute() {
                super.onPreExecute();
                dialog = CreateProgressDialog.show(context, null, null);
            }

            @Override
            protected String doInBackground(HttpRequestParams... params) {
                String response;

                WsLog.d(reqParam.getUrl().toString());
                HttpRequest request = HttpRequest.post(reqParam.getUrl().toString());
                try {
                    for (String key: reqParam.getParts().keySet()) {
                        Object obj = reqParam.getParts().get(key);
                        if(obj instanceof File)
                            request.part(key, (File) obj);
                        else if(obj instanceof String)
                            request.part(key, (String) obj);
                    }

                    response = request.body();
                    code = request.code();
                } catch (Exception exception) {
                    exception.printStackTrace();
                    code = ResponseCodes.CodeHttpError;
                    return null;
                } finally {
                }

                return response;
            }

            protected void onPostExecute(String response) {
                dialog.dismiss();
                WsLog.d("code:" + code + " /// response:" + response);

                if (listener != null) {
                    switch (code) {
                        case ResponseCodes.CodeHttpOk:
                            listener.onSuccess(response);
                            break;
                        case ResponseCodes.CodeHttpError:
                            listener.onFail(response);
                            break;
                        default:
                            listener.onError(code, response);
                            break;
                    }
                }
            }
        }.execute(reqParam);
    }

    // HttpRequestAsync.java 안에 추가
    public static void get(@NonNull final HttpRequestParams reqParam,
                           @Nullable final OnCompleteListener listener) {

        new AsyncTask<HttpRequestParams, Long, String>() {
            int code;

            @Override
            protected String doInBackground(HttpRequestParams... params) {
                String response;

                try {
                    // 기존 url + params를 쿼리스트링으로 붙이기
                    Uri baseUri = reqParam.getUrl();
                    Uri.Builder builder = baseUri.buildUpon();

                    if (reqParam.getParams() != null) {
                        for (WsNameValuePair pair : reqParam.getParams()) {
                            builder.appendQueryParameter(pair.getName(), pair.getValue());
                        }
                    }

                    Uri finalUri = builder.build();
                    WsLog.d("GET url = " + finalUri.toString());

                    HttpRequest request = HttpRequest.get(finalUri.toString());
                    response = request.body();
                    code = request.code();
                } catch (HttpRequest.HttpRequestException exception) {
                    code = ResponseCodes.CodeHttpError;
                    return null;
                }

                return response;
            }

            @Override
            protected void onPostExecute(String response) {
                WsLog.d("code:" + code + " /// response:" + response);

                if (listener != null) {
                    switch (code) {
                        case ResponseCodes.CodeHttpOk:
                            listener.onSuccess(response);
                            break;
                        case ResponseCodes.CodeHttpError:
                            listener.onFail(response);
                            break;
                        default:
                            listener.onError(code, response);
                            break;
                    }
                }
            }
        }.execute(reqParam);
    }

}
