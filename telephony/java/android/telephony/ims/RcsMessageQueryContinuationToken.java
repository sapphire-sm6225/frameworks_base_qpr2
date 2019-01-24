/*
 * Copyright (C) 2019 The Android Open Source Project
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

package android.telephony.ims;

import android.os.Parcel;

/**
 * A continuation token to provide for
 * {@link RcsMessageStore#getRcsMessages(RcsMessageQueryContinuationToken)}. Use this token to
 * break large queries into manageable chunks.
 *
 * @hide - TODO make this public. This class should not have any public methods however.
 */
public class RcsMessageQueryContinuationToken extends RcsQueryContinuationToken {
    /**
     * @hide
     */
    public static final String MESSAGE_QUERY_CONTINUATION_TOKEN =
            "message_query_continuation_token";

    /**
     * Constructor for RcsProvider to create new instances of this token.
     * @hide
     */
    public RcsMessageQueryContinuationToken(String rawQuery, int limit, int offset) {
        super(rawQuery, limit, offset);
    }

    /**
     * @hide
     */
    @Override
    public String getKey() {
        return MESSAGE_QUERY_CONTINUATION_TOKEN;
    }

    protected RcsMessageQueryContinuationToken(Parcel in) {
        super(in);
    }

    public static final Creator<RcsMessageQueryContinuationToken> CREATOR =
            new Creator<RcsMessageQueryContinuationToken>() {
                @Override
                public RcsMessageQueryContinuationToken createFromParcel(Parcel in) {
                    return new RcsMessageQueryContinuationToken(in);
                }

                @Override
                public RcsMessageQueryContinuationToken[] newArray(int size) {
                    return new RcsMessageQueryContinuationToken[size];
                }
            };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        super.writeToParcel(dest, flags);
    }
}
