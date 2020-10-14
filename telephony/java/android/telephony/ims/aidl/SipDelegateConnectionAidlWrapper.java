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

package android.telephony.ims.aidl;

import android.os.RemoteException;
import android.telephony.ims.DelegateConnectionMessageCallback;
import android.telephony.ims.SipDelegateConnection;
import android.telephony.ims.SipDelegateManager;
import android.telephony.ims.SipMessage;
import android.telephony.ims.aidl.ISipDelegateConnection;

/**
 * Wrapper class implementing SipDelegateConnection using AIDL.
 * @hide
 */
public class SipDelegateConnectionAidlWrapper implements SipDelegateConnection {

    private final ISipDelegateConnection mBinder;
    private final DelegateConnectionMessageCallback mMessageCallback;

    /**
     * Wrap the SipDelegateConnection binder and provide the correct messageCallback implementation
     * for the case where the message fails due to the remote being down.
     * @param binder ISipDelegateConnection binder that this class is wrapping.
     * @param messageCallback The callback used in the case of error.
     */
    public SipDelegateConnectionAidlWrapper(ISipDelegateConnection binder,
            DelegateConnectionMessageCallback messageCallback) {
        mBinder = binder;
        mMessageCallback = messageCallback;
    }

    @Override
    public void sendMessage(SipMessage sipMessage, int configVersion) {
        try {
            mBinder.sendMessage(sipMessage, configVersion);
        } catch (RemoteException e) {
            //TODO: parse transaction ID or throw IllegalArgumentException if the SipMessage
            // transaction ID can not be parsed.
            mMessageCallback.onMessageSendFailure(null /*transactionId*/,
                    SipDelegateManager.MESSAGE_FAILURE_REASON_DELEGATE_DEAD);
        }
    }

    @Override
    public void notifyMessageReceived(String viaTransactionId) {
        try {
            mBinder.notifyMessageReceived(viaTransactionId);
        } catch (RemoteException e) {
            // Nothing to do here, app will eventually get remote death callback.
        }
    }

    @Override
    public void notifyMessageReceiveError(String viaTransactionId, int reason) {
        try {
            mBinder.notifyMessageReceiveError(viaTransactionId, reason);
        } catch (RemoteException e) {
            // Nothing to do here, app will eventually get remote death callback.
        }
    }
}
