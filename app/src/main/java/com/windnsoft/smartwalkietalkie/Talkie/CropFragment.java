package com.windnsoft.smartwalkietalkie.Talkie;

import android.app.DialogFragment;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;
import com.canhub.cropper.CropImageView;
import com.windnsoft.smartwalkietalkie.Common.OnCompleteListener;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.R;

import java.io.File;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class CropFragment extends DialogFragment implements View.OnClickListener {
    public static final String TAG = "CropFragment";

    OnCompleteListener onCompleteListener;
    //    KropView cropView;
    String imageBitmap;
    Uri imageUri;
    CropImageView cropImageView;

    public static CropFragment newInstance() {
        CropFragment fragment = new CropFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(DialogFragment.STYLE_NO_TITLE, android.R.style.Theme_NoTitleBar);

    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_crop, container, false);

//        cropView = (KropView) view.findViewById(R.id.cropView);
//        if(bitmap!=null && cropView!=null){
//            cropView.setBitmap(BitmapFactory.decodeFile(bitmap));
//        }
//        ((ImageView)view.findViewById(R.id.imageView)).setImageURI(Uri.parse(bitmap));

        cropImageView = (CropImageView) view.findViewById(R.id.cropImageView);
        if (imageUri != null && cropImageView != null) {
            try {
                cropImageView.setAspectRatio(1,1);
                cropImageView.setImageUriAsync(imageUri);
            }catch (Exception e){
                Toast.makeText(getActivity(),"잘못된 동작입니다", Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(getActivity(),"사진이 올바르지 않습니다",Toast.LENGTH_SHORT).show();
        }
        view.findViewById(R.id.cropOkBtn).setOnClickListener(this);

        // 좌우 반전 버튼
        Button flipH = view.findViewById(R.id.btnRevert);
        flipH.setOnClickListener(v -> {
            Bitmap bmp = cropImageView.getCroppedImage();
            if (bmp != null) {
                Matrix matrix = new Matrix();
                matrix.preScale(-1f, 1f); // 좌우 반전
                Bitmap flipped = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), matrix, true);
                cropImageView.setImageBitmap(flipped);
            }
        });

        // 상하 반전 버튼
        Button flipV = view.findViewById(R.id.btnRotate);
        flipV.setOnClickListener(v -> {
            cropImageView.rotateImage(90); // 시계방향 90도 회전
        });

        return view;
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
    }

    @Override
    public void onDetach() {
        super.onDetach();
    }

    public CropFragment setOnCompleteListener(OnCompleteListener onCompleteListener) {
        this.onCompleteListener = onCompleteListener;
        return this;
    }

    public CropFragment setBitmap(String bitmap) {
        this.imageBitmap = bitmap;
        return this;
    }

    public CropFragment setBitmap(Uri bitmap) {
        this.imageUri = bitmap;
        return this;
    }

    @Override
    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.cropOkBtn:
                crop();
                dismiss();
                break;
        }
    }

    void crop() {
        File saveFile = new File(getActivity().getFilesDir(),"cropimage.jpg");
        if (saveFile.exists()) saveFile.delete();
        final Uri saveUri = Uri.fromFile(saveFile);
        cropImageView.setOnCropImageCompleteListener(new CropImageView.OnCropImageCompleteListener() {
            @Override
            public void onCropImageComplete(CropImageView view, CropImageView.CropResult result) {
                if (onCompleteListener != null)
                    onCompleteListener.onComplete(saveUri);
                WsLog.w("crop saved:"+saveUri.toString());
            }
        });
        cropImageView.croppedImageAsync( Bitmap.CompressFormat.JPEG, 70, 400, 400, CropImageView.RequestSizeOptions.RESIZE_INSIDE, saveUri);
    }

}
