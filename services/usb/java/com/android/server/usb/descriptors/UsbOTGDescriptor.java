/*
 * Copyright (C) 2020 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.android.server.usb.descriptors;

import com.android.server.usb.descriptors.report.ReportCanvas;

/**
 * @hide
 * A USB OTG (OTG Descriptor).
 * see OTG1_0a.pdf - 6.4
 */
public final class UsbOTGDescriptor extends UsbDescriptor {
    private static final String TAG = "UsbOTGDescriptor";

    private byte mDescriptorLen;    // Size of descriptor.
    private byte mDescriptorType;   // OTG type = 9.
    private byte mAttributes;       // Attribute Fields
                                    // D0: SRP support.
                                    // D1: HNP support.
                                    // D2-7: Reserved.

    public static final int MASK_ATTRIBS_SRP = 0b00000001;
    public static final int SRP_SUPPORT = 0x01;

    public static final int MASK_ATTRIBS_HNP = 0b00000010;
    public static final int HNP_SUPPORT = 0x01;

    public UsbOTGDescriptor(int length, byte type) {
        super(length, type);
        mHierarchyLevel = 2;
    }

    public int getAttributes() {
        return mAttributes;
    }

    public int getSRP() {
        return mAttributes & MASK_ATTRIBS_SRP;
    }

    public int getHNP() {
        return mAttributes & MASK_ATTRIBS_HNP;
    }

    public byte getDescriptorType() {
        return mDescriptorType;
    }

    public int getDescriptorLen() {
        return mDescriptorLen;
    }

    @Override
    public int parseRawDescriptors(ByteStream stream) {
        mDescriptorLen = stream.getByte();
        mDescriptorType = stream.getByte();
        mAttributes = stream.getByte();

        return mLength;
    }

    @Override
    public void report(ReportCanvas canvas) {
        super.report(canvas);

        canvas.openList();
        canvas.writeListItem("SRP: " + ReportCanvas.getBCDString(getSRP()));
        canvas.writeListItem("HNP: " + ReportCanvas.getBCDString(getHNP()));
        canvas.writeListItem(" Descriptors Len: " + getDescriptorLen());
        canvas.closeList();
    }
}
