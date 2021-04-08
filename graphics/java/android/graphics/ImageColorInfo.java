/*----------------------------------------------------------------------------*
 * Copyright Statement:                                                       *
 *                                                                            *
 *   This software/firmware and related documentation ("MediaTek Software")   *
 * are protected under international and related jurisdictions'copyright laws *
 * as unpublished works. The information contained herein is confidential and *
 * proprietary to MediaTek Inc. Without the prior written permission of       *
 * MediaTek Inc., any reproduction, modification, use or disclosure of        *
 * MediaTek Software, and information contained herein, in whole or in part,  *
 * shall be strictly prohibited.                                              *
 * MediaTek Inc. Copyright (C) 2020. All rights reserved.                     *
 *                                                                            *
 *   BY OPENING THIS FILE, RECEIVER HEREBY UNEQUIVOCALLY ACKNOWLEDGES AND     *
 * AGREES TO THE FOLLOWING:                                                   *
 *                                                                            *
 *   1)Any and all intellectual property rights (including without            *
 * limitation, patent, copyright, and trade secrets) in and to this           *
 * Software/firmware and related documentation ("MediaTek Software") shall    *
 * remain the exclusive property of MediaTek Inc. Any and all intellectual    *
 * property rights (including without limitation, patent, copyright, and      *
 * trade secrets) in and to any modifications and derivatives to MediaTek     *
 * Software, whoever made, shall also remain the exclusive property of        *
 * MediaTek Inc.  Nothing herein shall be construed as any transfer of any    *
 * title to any intellectual property right in MediaTek Software to Receiver. *
 *                                                                            *
 *   2)This MediaTek Software Receiver received from MediaTek Inc. and/or its *
 * representatives is provided to Receiver on an "AS IS" basis only.          *
 * MediaTek Inc. expressly disclaims all warranties, expressed or implied,    *
 * including but not limited to any implied warranties of merchantability,    *
 * non-infringement and fitness for a particular purpose and any warranties   *
 * arising out of course of performance, course of dealing or usage of trade. *
 * MediaTek Inc. does not provide any warranty whatsoever with respect to the *
 * software of any third party which may be used by, incorporated in, or      *
 * supplied with the MediaTek Software, and Receiver agrees to look only to   *
 * such third parties for any warranty claim relating thereto.  Receiver      *
 * expressly acknowledges that it is Receiver's sole responsibility to obtain *
 * from any third party all proper licenses contained in or delivered with    *
 * MediaTek Software.  MediaTek is not responsible for any MediaTek Software  *
 * releases made to Receiver's specifications or to conform to a particular   *
 * standard or open forum.                                                    *
 *                                                                            *
 *   3)Receiver further acknowledge that Receiver may, either presently       *
 * and/or in the future, instruct MediaTek Inc. to assist it in the           *
 * development and the implementation, in accordance with Receiver's designs, *
 * of certain softwares relating to Receiver's product(s) (the "Services").   *
 * Except as may be otherwise agreed to in writing, no warranties of any      *
 * kind, whether express or implied, are given by MediaTek Inc. with respect  *
 * to the Services provided, and the Services are provided on an "AS IS"      *
 * basis. Receiver further acknowledges that the Services may contain errors  *
 * that testing is important and it is solely responsible for fully testing   *
 * the Services and/or derivatives thereof before they are used, sublicensed  *
 * or distributed. Should there be any third party action brought against     *
 * MediaTek Inc. arising out of or relating to the Services, Receiver agree   *
 * to fully indemnify and hold MediaTek Inc. harmless.  If the parties        *
 * mutually agree to enter into or continue a business relationship or other  *
 * arrangement, the terms and conditions set forth herein shall remain        *
 * effective and, unless explicitly stated otherwise, shall prevail in the    *
 * event of a conflict in the terms in any agreements entered into between    *
 * the parties.                                                               *
 *                                                                            *
 *   4)Receiver's sole and exclusive remedy and MediaTek Inc.'s entire and    *
 * cumulative liability with respect to MediaTek Software released hereunder  *
 * will be, at MediaTek Inc.'s sole discretion, to replace or revise the      *
 * MediaTek Software at issue.                                                *
 *                                                                            *
 *   5)The transaction contemplated hereunder shall be construed in           *
 * accordance with the laws of Singapore, excluding its conflict of laws      *
 * principles.  Any disputes, controversies or claims arising thereof and     *
 * related thereto shall be settled via arbitration in Singapore, under the   *
 * then current rules of the International Chamber of Commerce (ICC).  The    *
 * arbitration shall be conducted in English. The awards of the arbitration   *
 * shall be final and binding upon both parties and shall be entered and      *
 * enforceable in any court of competent jurisdiction.                        *
 *---------------------------------------------------------------------------*/

package android.graphics;

import android.os.Parcel;
import android.os.Parcelable;
import android.annotation.NonNull;
import android.annotation.Nullable;

import java.util.Arrays;
import java.nio.ByteBuffer;

//Mediatek Android Patch Begin, {ImageColorInfo class}
/** Stores color info.
*
*/
public final class ImageColorInfo implements Parcelable {

    private static final String TAG = "MTK_imgColorInfo";
    /**
     * The color space of the image. Valid values are {@link MediaFormat#ColorStandard}
     */
    private int colorStandard;

    /**
     * The color range of the image. Valid values are {@link MediaFormat#ColorRange}
     */
    private int colorRange;

    /**
     * The color transfer of the image. Valid values are {@link MediaFormat#ColorTransfer}
     */
    private int colorTransfer;

    /** 
    * HdrStaticInfo as defined in CTA-861.3, or null if none specified. 
    */
    @NonNull
    private byte[] hdrStaticInfo;

    // Lazily initialized hashcode.
    private int hashCode;

    /**
     * Constructs the ColorInfo.
     *
     * @param colorSpace The color space of the video.
     * @param colorRange The color range of the video.
     * @param colorTransfer The color transfer characteristics of the video.
     * @param hdrStaticInfo HdrStaticInfo as defined in CTA-861.3, or null if none specified.
     */
    public ImageColorInfo(int colorStandard, int colorRange, int colorTransfer, @NonNull byte[] hdrStaticInfo) {
        this.colorStandard = colorStandard;
        this.colorRange = colorRange;
        this.colorTransfer = colorTransfer;
        this.hdrStaticInfo = hdrStaticInfo;
    }

    @SuppressWarnings("ResourceType")
    /* package */ ImageColorInfo(Parcel in) {
        colorStandard = in.readInt();
        colorRange = in.readInt();
        colorTransfer = in.readInt();
        // boolean hasHdrStaticInfo = Util.readBoolean(in);
        // hdrStaticInfo = hasHdrStaticInfo ? in.createByteArray() : null;
        hdrStaticInfo = in.createByteArray();
    }

    /* Parcelable implementation.
    *
    */
    public boolean equals(Object obj) {
      if (this == obj) {
        return true;
      }
      if (obj == null || getClass() != obj.getClass()) {
        return false;
      }
      ImageColorInfo other = (ImageColorInfo) obj;
      return colorStandard == other.colorStandard
          && colorRange == other.colorRange
          && colorTransfer == other.colorTransfer
          && Arrays.equals(hdrStaticInfo, other.hdrStaticInfo);
     }

     @Override
     public String toString() {
       return "ColorInfo(" + colorStandard + ", " + colorRange + ", " + colorTransfer
           + ", " + (hdrStaticInfo != null) + ")";
     }

     @Override
     public int hashCode() {
       if (hashCode == 0) {
         int result = 17;
         result = 31 * result + colorStandard;
         result = 31 * result + colorRange;
         result = 31 * result + colorTransfer;
         result = 31 * result + Arrays.hashCode(hdrStaticInfo);
         hashCode = result;
       }
       return hashCode;
     }
 
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(@NonNull Parcel dest, int flags) {
        dest.writeInt(colorStandard);
        dest.writeInt(colorRange);
        dest.writeInt(colorTransfer); 
        // Util.writeBoolean(dest, hdrStaticInfo != null);
        if (hdrStaticInfo != null) {
            dest.writeByteArray(hdrStaticInfo);
        }
    }

    @NonNull
    public static final Parcelable.Creator<ImageColorInfo> CREATOR =
            new Parcelable.Creator<ImageColorInfo>() {
                @Override
                public ImageColorInfo createFromParcel(Parcel in) {
                    return new ImageColorInfo(in);
                }

                @Override
                public ImageColorInfo[] newArray(int size) {
                    return new ImageColorInfo[size];
                }
            };

    public int getStandard() {
        return colorStandard;
    }

    public int getColorRange() {
        return colorRange;
    }

    public int getColorTransfer() {
        return colorTransfer;
    }

    @NonNull
    public byte[] getHdrStaticInfo() {
        return hdrStaticInfo;
    }
}
//Mediatek Android Patch End


