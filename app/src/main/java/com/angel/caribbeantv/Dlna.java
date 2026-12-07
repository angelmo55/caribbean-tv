package com.angel.caribbeantv;

import android.os.SystemClock;
import android.text.TextUtils;
import android.util.Xml;
import org.xmlpull.v1.XmlPullParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.Proxy;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class Dlna {
    private static final String PREFIX = "urn:schemas-upnp-org:service:AVTransport:";

    static final class Receiver {
        final String name, service;
        final URL control;

        Receiver(String name, String service, URL control) {
            this.name = name;
            this.service = service;
            this.control = control;
        }

        void play(String url, String title, String mime) throws IOException {
            String metadata = "<DIDL-Lite xmlns='urn:schemas-upnp-org:metadata-1-0/DIDL-Lite/'"
                + " xmlns:dc='http://purl.org/dc/elements/1.1/' xmlns:upnp='urn:schemas-upnp-org:metadata-1-0/upnp/'>"
                + "<item id='0' parentID='-1' restricted='1'><dc:title>" + escape(title)
                + "</dc:title><upnp:class>object.item.videoItem</upnp:class><res protocolInfo='http-get:*:"
                + escape(mime) + ":*'>" + escape(url) + "</res></item></DIDL-Lite>";
            command("SetAVTransportURI", "<CurrentURI>" + escape(url)
                + "</CurrentURI><CurrentURIMetaData>" + escape(metadata) + "</CurrentURIMetaData>");
            command("Play", "<Speed>1</Speed>");
        }

        void stop() throws IOException {
            command("Stop", "");
        }

        private void command(String action, String args) throws IOException {
            String body = "<?xml version='1.0' encoding='utf-8'?>"
                + "<s:Envelope xmlns:s='http://schemas.xmlsoap.org/soap/envelope/'"
                + " s:encodingStyle='http://schemas.xmlsoap.org/soap/encoding/'><s:Body><u:"
                + action + " xmlns:u='" + service + "'><InstanceID>0</InstanceID>"
                + args + "</u:" + action + "></s:Body></s:Envelope>";
            HttpURLConnection connection = open(control);
            try {
                byte[] payload = body.getBytes(StandardCharsets.UTF_8);
                connection.setRequestMethod("POST");
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "text/xml; charset=utf-8");
                connection.setRequestProperty("SOAPACTION", "\"" + service + "#" + action + "\"");
                connection.setFixedLengthStreamingMode(payload.length);
                try (OutputStream out = connection.getOutputStream()) {
                    out.write(payload);
                }
                if (connection.getResponseCode() != 200) {
                    throw new IOException("A TV recusou " + action + ". Verifique o formato e a fonte do vídeo.");
                }
            } finally {
                connection.disconnect();
            }
        }
    }

    static List<Receiver> discover() throws IOException {
        InetAddress multicast = InetAddress.getByName("239.255.255.250");
        Set<URL> locations = new LinkedHashSet<>();
        try (DatagramSocket socket = new DatagramSocket()) {
            for (String target : new String[]{"urn:schemas-upnp-org:device:MediaRenderer:1", PREFIX + "1"}) {
                byte[] request = ("M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\n"
                    + "MAN: \"ssdp:discover\"\r\nMX: 2\r\nST: " + target + "\r\n\r\n")
                    .getBytes(StandardCharsets.US_ASCII);
                socket.send(new DatagramPacket(request, request.length, multicast, 1900));
            }
            long deadline = SystemClock.elapsedRealtime() + 3000;
            byte[] buffer = new byte[8192];
            while (locations.size() < 16) {
                int wait = (int) (deadline - SystemClock.elapsedRealtime());
                if (wait <= 0) break;
                socket.setSoTimeout(wait);
                DatagramPacket reply = new DatagramPacket(buffer, buffer.length);
                try {
                    socket.receive(reply);
                } catch (SocketTimeoutException done) {
                    break;
                }
                String response = new String(buffer, 0, reply.getLength(), StandardCharsets.ISO_8859_1);
                if (!response.startsWith("HTTP/1.1 200 ")) continue;
                for (String header : response.split("\r\n")) {
                    if (!header.regionMatches(true, 0, "location:", 0, 9)) continue;
                    try {
                        URL location = new URL(header.substring(9).trim());
                        if (samePeer(location, reply.getAddress().getHostAddress())
                            && (reply.getAddress().isSiteLocalAddress() || reply.getAddress().isLinkLocalAddress())) {
                            locations.add(location);
                        }
                    } catch (IOException ignored) { }
                    break;
                }
            }
        }
        Map<String, Receiver> receivers = new LinkedHashMap<>();
        long deadline = SystemClock.elapsedRealtime() + 5000;
        for (URL location : locations) {
            if (SystemClock.elapsedRealtime() >= deadline) break;
            try {
                Receiver receiver = describe(location);
                if (receiver != null) receivers.put(receiver.control.toExternalForm(), receiver);
            } catch (Exception ignored) {
                // A device with an invalid or unreachable description cannot receive media.
            }
        }
        return new ArrayList<>(receivers.values());
    }

    private static Receiver describe(URL location) throws Exception {
        HttpURLConnection connection = open(location);
        try (InputStream body = connection.getInputStream()) {
            XmlPullParser xml = Xml.newPullParser();
            xml.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false);
            xml.setInput(body, null);
            String name = location.getHost(), service = "", path = "";
            for (int event = xml.nextToken(); event != XmlPullParser.END_DOCUMENT; event = xml.next()) {
                if (event == XmlPullParser.DOCDECL) return null;
                if (event == XmlPullParser.START_TAG) {
                    switch (xml.getName()) {
                        case "friendlyName": name = xml.nextText().trim(); break;
                        case "service": service = path = ""; break;
                        case "serviceType": service = xml.nextText().trim(); break;
                        case "controlURL": path = xml.nextText().trim(); break;
                    }
                } else if (event == XmlPullParser.END_TAG && "service".equals(xml.getName())
                    && service.matches(PREFIX + "[1-9][0-9]*") && !path.isEmpty()) {
                    URL control = new URL(location, path);
                    if (samePeer(control, location.getHost())) {
                        return new Receiver(name.isEmpty() ? location.getHost() : name, service, control);
                    }
                }
            }
            return null;
        } finally {
            connection.disconnect();
        }
    }

    private static boolean samePeer(URL url, String address) {
        return "http".equals(url.getProtocol()) && address.equals(url.getHost()) && url.getUserInfo() == null;
    }

    private static HttpURLConnection open(URL endpoint) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) endpoint.openConnection(Proxy.NO_PROXY);
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(1800);
        connection.setReadTimeout(2000);
        return connection;
    }

    private static String escape(String value) {
        return TextUtils.htmlEncode(value);
    }
}
