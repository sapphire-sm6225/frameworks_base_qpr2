/*
 * Copyright (C) 2017 The Android Open Source Project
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

package android.net.netlink;

import static android.net.netlink.NetlinkConstants.alignedLengthOf;
import static android.net.netlink.StructNlAttr.makeNested;
import static android.net.netlink.StructNlAttr.NLA_HEADERLEN;
import static android.net.netlink.StructNlMsgHdr.NLM_F_ACK;
import static android.net.netlink.StructNlMsgHdr.NLM_F_DUMP;
import static android.net.netlink.StructNlMsgHdr.NLM_F_REPLACE;
import static android.net.netlink.StructNlMsgHdr.NLM_F_REQUEST;
import static android.net.util.NetworkConstants.IPV4_ADDR_LEN;
import static java.nio.ByteOrder.BIG_ENDIAN;

import android.system.OsConstants;
import android.util.Log;
import libcore.io.SizeOf;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;


/**
 * A NetlinkMessage subclass for netlink conntrack messages.
 *
 * see also: &lt;linux_src&gt;/include/uapi/linux/netfilter/nfnetlink_conntrack.h
 *
 * @hide
 */
public class ConntrackMessage extends NetlinkMessage {
    public static final int STRUCT_SIZE = StructNlMsgHdr.STRUCT_SIZE + StructNfGenMsg.STRUCT_SIZE;

    public static final short NFNL_SUBSYS_CTNETLINK = 1;
    public static final short IPCTNL_MSG_CT_NEW = 0;

    // enum ctattr_type
    public static final short CTA_TUPLE_ORIG  = 1;
    public static final short CTA_TUPLE_REPLY = 2;
    public static final short CTA_TIMEOUT     = 7;

    // enum ctattr_tuple
    public static final short CTA_TUPLE_IP    = 1;
    public static final short CTA_TUPLE_PROTO = 2;

    // enum ctattr_ip
    public static final short CTA_IP_V4_SRC = 1;
    public static final short CTA_IP_V4_DST = 2;

    // enum ctattr_l4proto
    public static final short CTA_PROTO_NUM      = 1;
    public static final short CTA_PROTO_SRC_PORT = 2;
    public static final short CTA_PROTO_DST_PORT = 3;

    private static final int CTA_IPV4_LEN        = NLA_HEADERLEN + IPV4_ADDR_LEN;
    private static final int CTA_TUPLE_IPV4_LEN  = NLA_HEADERLEN + 2*CTA_IPV4_LEN;
    private static final int CTA_PROTO_LEN       = NLA_HEADERLEN + alignedLengthOf(1);
    private static final int CTA_PORT_LEN        = NLA_HEADERLEN + alignedLengthOf(SizeOf.SHORT);
    private static final int CTA_TUPLE_PROTO_LEN = NLA_HEADERLEN + CTA_PROTO_LEN + 2*CTA_PORT_LEN;
    private static final int CTA_TUPLE_ORIG_IPV4_LEN =
            NLA_HEADERLEN + CTA_TUPLE_IPV4_LEN + CTA_TUPLE_PROTO_LEN;
    private static final int CTA_TIMEOUT_LEN     = NLA_HEADERLEN + alignedLengthOf(SizeOf.INT);

    public static byte[] newIPv4UpdateRequest(
            int proto, Inet4Address src, int sport, Inet4Address dst, int dport, int timeoutSec) {
        final int CT_IPV4_TIMEOUT_UPDATE_LEN = CTA_TUPLE_ORIG_IPV4_LEN + CTA_TIMEOUT_LEN;
        final byte[] bytes = new byte[STRUCT_SIZE + CT_IPV4_TIMEOUT_UPDATE_LEN];
        final ByteBuffer byteBuffer = ByteBuffer.wrap(bytes);
        byteBuffer.order(ByteOrder.nativeOrder());

        final ConntrackMessage ctmsg = new ConntrackMessage();
        ctmsg.mHeader.nlmsg_len = bytes.length;
        ctmsg.mHeader.nlmsg_type = (NFNL_SUBSYS_CTNETLINK << 8) | IPCTNL_MSG_CT_NEW;
        ctmsg.mHeader.nlmsg_flags = NLM_F_REQUEST | NLM_F_ACK;
        ctmsg.mHeader.nlmsg_seq = 1;
        ctmsg.pack(byteBuffer);

        // *** STYLE WARNING ***
        //
        // Code below this point uses extra block indentation to highlight the
        // packing of nested tuple netlink attribute types.

        byteBuffer.putShort((short) (CTA_TUPLE_ORIG_IPV4_LEN));
        byteBuffer.putShort(makeNested(CTA_TUPLE_ORIG));
        {
            byteBuffer.putShort((short) (CTA_TUPLE_IPV4_LEN));
            byteBuffer.putShort(makeNested(CTA_TUPLE_IP));
            {
                final StructNlAttr src4 = new StructNlAttr();
                src4.nla_len = (short) (CTA_IPV4_LEN);
                src4.nla_type = CTA_IP_V4_SRC;
                src4.nla_value = src.getAddress();
                src4.pack(byteBuffer);

                final StructNlAttr dst4 = new StructNlAttr();
                dst4.nla_len = (short) (CTA_IPV4_LEN);
                dst4.nla_type = CTA_IP_V4_DST;
                dst4.nla_value = dst.getAddress();
                dst4.pack(byteBuffer);
            }

            byteBuffer.putShort((short) (CTA_TUPLE_PROTO_LEN));
            byteBuffer.putShort(makeNested(CTA_TUPLE_PROTO));
            {
                StructNlAttr.pack(byteBuffer, CTA_PROTO_NUM, (byte) proto);
                StructNlAttr.pack(byteBuffer, CTA_PROTO_SRC_PORT, (short) sport, BIG_ENDIAN);
                StructNlAttr.pack(byteBuffer, CTA_PROTO_DST_PORT, (short) dport, BIG_ENDIAN);
            }
        }

        byteBuffer.putShort((short) (CTA_TIMEOUT_LEN));
        byteBuffer.putShort(CTA_TIMEOUT);
        byteBuffer.putInt(timeoutSec);

        return bytes;
    }

    protected StructNfGenMsg mNfGenMsg;

    private ConntrackMessage() {
        super(new StructNlMsgHdr());
        mNfGenMsg = new StructNfGenMsg((byte) OsConstants.AF_INET);
    }

    public void pack(ByteBuffer byteBuffer) {
        mHeader.pack(byteBuffer);
        mNfGenMsg.pack(byteBuffer);
    }
}
