package com.angel.caribbeantv;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.*;

final class SaimoCatalog {
  static final String CHANNELS = "https://fonte.example.invalid/";
  static final String VIDEOS = "https://fonte.example.invalid/";
  static final String PROFILE = "saimo";
  private static final String LETTERS = "#ABCDEFGHIJKLMNOPQRSTUVWXYZ";
  private static final Pattern YEAR = Pattern.compile("^(.*?)\\s*\\((\\d{4})\\)$");
  private static final Pattern ATTRIBUTE = Pattern.compile("([\\w-]+)=\"([^\"]*)\"");
  private static final long TTL = 15 * 60 * 1000L;

  static final int LARGE_TEXT_LIMIT=192*1024*1024;
  interface ReaderFetcher {Reader open(String url,int limit)throws Exception;default void clear(){}}

  interface Fetcher {
    String fetch(String url, int limit) throws Exception;
  }

  private final Fetcher fetcher;
  private final ReaderFetcher readerFetcher;
  private final Map<String, String> files = new LinkedHashMap<>(12, .75f, true);
  private long expires;
  private final Map<String,List<JSONObject>> extraIndexes=new HashMap<>();private long extraExpires;
  private final Map<String,Guide> guideCache=new LinkedHashMap<>();
  private final Map<String,Long> guideTimes=new HashMap<>();

  SaimoCatalog(Fetcher fetcher) {this(fetcher,null);}
  SaimoCatalog(Fetcher fetcher,ReaderFetcher readerFetcher){this.fetcher=fetcher;this.readerFetcher=readerFetcher;}
  private BufferedReader reader(String url,int limit)throws Exception{Reader source=readerFetcher==null?new StringReader(file(url,limit)):readerFetcher.open(url,limit);return source instanceof BufferedReader?(BufferedReader)source:new BufferedReader(source,32768);}

  private String file(String url, int limit) throws Exception {
    synchronized (files) {
      if (System.currentTimeMillis() > expires) {
        files.clear();
        expires = System.currentTimeMillis() + TTL;
      }
      String value = files.get(url);
      if (value != null) return value;
    }
    String value = fetcher.fetch(url, limit);
    synchronized (files) {
      // Keep only a few text files in memory on TV hardware.
      if (value.length() <= 2_000_000 || url.endsWith("/fichas.txt") && value.length() <= 5_000_000) {
        files.put(url, value);
        while (files.size() > 6) files.remove(files.keySet().iterator().next());
      }
    }
    return value;
  }

  void refresh() {
    if(readerFetcher!=null)readerFetcher.clear();
    synchronized(extraIndexes){extraIndexes.clear();extraExpires=0;}
    synchronized (files) { files.clear(); }
    synchronized(guideCache){guideCache.clear();guideTimes.clear();}
  }

  private String optional(String url, int limit) {
    try { return file(url, limit); }
    catch (Exception ignored) { return ""; }
  }

  List<JSONObject> liveFresh()throws Exception{synchronized(files){files.remove(CHANNELS+"catalogo.txt");files.remove(CHANNELS+"canais.txt");}return live("",false);}

  List<JSONObject> live(String customList, boolean radio) throws Exception {
    if (radio) return radios(file(CHANNELS + "radios.txt", 512_000));
    if (!customList.isEmpty()) return channels(file(customList, 4_000_000), "");
    String main = optional(CHANNELS + "catalogo.txt", 4_000_000);
    String supplemental = optional(CHANNELS + "canais.txt", 4_000_000);
    if (main.isEmpty() && supplemental.isEmpty()) throw new IOException("Listas de canales no disponibles");
    return channels(main, supplemental);
  }

  private static List<JSONObject> radios(String input) throws Exception {
    List<JSONObject> results = new ArrayList<>();
    for (String line : lines(input)) {
      String[] cells = line.split("\\|", -1);
      if (cells.length < 2 || cells[0].trim().isEmpty() || !PlaybackRoutes.isWeb(cells[1].trim())) continue;
      JSONObject element = liveItem("radio", cells[0].trim(), "Rádios", cells.length > 2 ? cells[2].trim() : "");
      element.getJSONArray("streams").put(source(cells[1].trim(), "Caribbean TV", "", ""));
      results.add(element);
    }
    return results;
  }

  static List<JSONObject> channels(String main, String supplemental) throws Exception {
    Map<String, JSONObject> all = new LinkedHashMap<>();
    parseChannels(main, all);
    parseChannels(supplemental, all);
    List<JSONObject> result = new ArrayList<>();
    for (JSONObject channel : all.values()) result.add(channel);
    return result;
  }

  private static void parseChannels(String input, Map<String, JSONObject> all) throws Exception {
    if (input.replace("\ufeff", "").trim().startsWith("#EXTM3U")) {
      String title = "", group = "", logo = "";
      for (String line : lines(input)) {
        if (line.startsWith("#EXTINF")) {
          int comma = separator(line, ',');
          title = comma < 0 ? "" : line.substring(comma + 1).trim();
          Map<String, String> attributes = new HashMap<>();
          Matcher matcher = ATTRIBUTE.matcher(comma < 0 ? line : line.substring(0, comma));
          while (matcher.find()) attributes.put(matcher.group(1), matcher.group(2));
          group = attributes.containsKey("group-title") ? attributes.get("group-title") : "";
          logo = attributes.containsKey("tvg-logo") ? attributes.get("tvg-logo") : "";
        } else if (!line.startsWith("#") && !title.isEmpty() && PlaybackRoutes.isWeb(line)) {
          JSONObject channel = channel(all, title);
          if (channel.optString("group").isEmpty()) channel.put("group", group);
          if (channel.optString("logo").isEmpty()) channel.put("logo", logo);
          appendUnique(channel.getJSONArray("streams"), source(line, "M3U", "", ""));
          title = "";
        }
      }
      return;
    }

    JSONObject channel = null;
    String url = "", referer = "", agent = "", label = "";
    boolean protectedSource = false;
    for (String line : lines(input + "\ncanal:")) {
      if (line.startsWith("#")) continue;
      int colon = line.indexOf(':');
      if (colon < 0) continue;
      String field = line.substring(0, colon).trim().toLowerCase(Locale.ROOT);
      String value = line.substring(colon + 1).trim();
      if ("canal".equals(field) || "fonte".equals(field)) {
        if (channel != null && !protectedSource && PlaybackRoutes.isWeb(url))
          appendUnique(channel.getJSONArray("streams"), source(url, label, referer, agent));
        url = referer = agent = label = "";
        protectedSource = false;
        if ("canal".equals(field)) channel = value.isEmpty() ? null : channel(all, value);
        else url = value;
      } else if (channel != null) {
        switch (field) {
          case "logo": channel.put("logo", value); break;
          case "categoria": channel.put("group", value); break;
          case "referer": referer = value; break;
          case "agente": agent = value; break;
          case "nome": case "qualidade": label = value; break;
          case "chave": protectedSource = !value.isEmpty(); break;
          default: break;
        }
      }
    }
  }

  private static int separator(String line, char character) {
    boolean quoted = false;
    for (int i = 0; i < line.length(); i++) {
      if (line.charAt(i) == '"') quoted = !quoted;
      else if (!quoted && line.charAt(i) == character) return i;
    }
    return -1;
  }

  private static JSONObject channel(Map<String, JSONObject> all, String title) throws JSONException {
    String key = searchKey(title).replaceFirst(" (?:hd|fhd)$", "");
    JSONObject item = all.get(key);
    if (item == null) {
      item = liveItem("live", title, "", "");
      all.put(key, item);
    }
    return item;
  }

  private static JSONObject liveItem(String type, String name, String group, String logo) throws JSONException {
    return meta(type, name, "", "", "").put("group", group).put("logo", logo).put("streams", new JSONArray());
  }

  private static JSONObject meta(String type, String full, String year, String letter, String chunk) throws JSONException {
    String name = full;
    Matcher matcher = YEAR.matcher(full);
    if (matcher.matches()) {
      name = matcher.group(1);
      if (year.isEmpty()) year = matcher.group(2);
    }
    String identity = type + "|" + full + "|" + year;
    return new JSONObject().put("id", "saimo:" + UUID.nameUUIDFromBytes(identity.getBytes(StandardCharsets.UTF_8)))
        .put("type", type).put("name", name).put("_saimoName", full).put("year", year).put("_saimoYear",year)
        .put("_saimoLetter", letter).put("_saimoChunk", chunk).put("_addon", PROFILE);
  }

  private static JSONObject source(String url, String label, String referer, String agent) throws JSONException {
    JSONObject item = new JSONObject().put("url", url).put("name", label.isEmpty() ? "Caribbean TV" : label)
        .put("_profile", PROFILE);
    JSONObject headers = new JSONObject();
    if (!referer.isEmpty()) headers.put("Referer", referer);
    if (!agent.isEmpty()) headers.put("User-Agent", agent);
    if (headers.length() > 0) item.put("behaviorHints", new JSONObject()
        .put("proxyHeaders", new JSONObject().put("request", headers)));
    return item;
  }

  private static void appendUnique(JSONArray sources, JSONObject item) {
    String key = PlaybackRoutes.key(item);
    for (int i = 0; i < sources.length(); i++)
      if (key.equals(PlaybackRoutes.key(sources.optJSONObject(i)))) return;
    sources.put(item);
  }

  private static JSONObject extraMeta(String type,String[] fields,String path)throws JSONException{
    JSONObject item=meta(type,fields[0],fields.length>1?fields[1]:"",initial(fields[0]),path);
    if(fields.length>2&&fields[2].matches("[0-9]+"))item.put("_tmdbId",fields[2]);
    item.put("name",org.jsoup.parser.Parser.unescapeEntities(item.optString("name"),false));return item;
  }

  private List<JSONObject> extraHeaders(String type)throws Exception{
    synchronized(extraIndexes){long now=System.currentTimeMillis();if(now>extraExpires){extraIndexes.clear();extraExpires=now+TTL;}List<JSONObject> cached=extraIndexes.get(type);if(cached!=null)return cached;String path=extra(type);List<JSONObject> items=new ArrayList<>();try(BufferedReader in=reader(VIDEOS+path,LARGE_TEXT_LIMIT)){for(String line;(line=in.readLine())!=null;){line=line.replace("\ufeff","");if(line.startsWith("@"))items.add(extraMeta(type,line.substring(1).split("\t",-1),path));}}extraIndexes.put(type,items);return items;}
  }

  List<JSONObject> browse(String type,String letter)throws Exception{
    List<JSONObject> results=new ArrayList<>();String path=extra(type);
    if(!path.isEmpty()){
      for(JSONObject item:extraHeaders(type))if(letter.equals(item.optString("_saimoLetter")))results.add(new JSONObject(item.toString()));
    }else{
      path=listings(type,letter);try(BufferedReader in=reader(VIDEOS+path,LARGE_TEXT_LIMIT)){for(String line;(line=in.readLine())!=null;){String[] fields=line.replace("\ufeff","").split("\t",-1);boolean movie="movie".equals(type);if(fields[0].isEmpty()||fields.length<(movie?2:4))continue;results.add(meta(type,fields[0],movie?"":fields[1],letter,movie?"":fields[2]));}}
    }return results;
  }

  List<JSONObject> highlights() throws Exception {
    List<JSONObject> result = new ArrayList<>();
    String images = "https://image.tmdb.org/t/p/w342";
    for (String row : lines(file(VIDEOS + "destaques.txt", 300_000))) {
      if (row.startsWith("capa:")) {
        String base = row.substring(5).trim();
        if (PlaybackRoutes.isWeb(base)) images = base.replaceFirst("/+$", "");
      }
      String[] fields = row.split("\t", -1);
      if (fields.length < 4 || !"f".equals(fields[0]) && !"s".equals(fields[0])) continue;
      String title = fields[1], year = fields[3], letter = fields[2];
      JSONObject item = meta("f".equals(fields[0]) ? "movie" : "series", title, year, letter, "");
      if (fields.length >= 5) {
        String poster = fields[4].startsWith("/") ? images + fields[4] : fields[4];
        if (PlaybackRoutes.isWeb(poster)) item.put("poster", poster);
      }
      boolean duplicate=false;for(JSONObject existing:result)if(existing.optString("id").equals(item.optString("id"))){duplicate=true;break;}if(!duplicate)result.add(item);
    }
    return result;
  }

  static final class Guide {
    final List<SaimoGuide.Programme> programmes;
    final String website;
    final String source;

    Guide(List<SaimoGuide.Programme> programmes, String website) {
      this(programmes,website,"XMLTV");
    }

    Guide(List<SaimoGuide.Programme> programmes,String website,String source){
      this.programmes = programmes;
      this.website = website;
      this.source=source;
    }
  }

  Guide guide(String channel) {
    long time=System.currentTimeMillis();synchronized(guideCache){Guide cached=guideCache.get(channel);Long at=guideTimes.get(channel);if(cached!=null&&at!=null&&time-at<300000L)return cached;}
    String config = optional(CHANNELS + "guia.txt", 300_000);
    String alias = SaimoGuide.channelAlias(config, channel);
    String website = SaimoGuide.webGuide(config, channel);
    long now = System.currentTimeMillis();
    String page=SaimoGuide.meuGuiaUrl(config,channel);
    if(!page.isEmpty())try{String code=page.substring(page.lastIndexOf('/')+1);List<SaimoGuide.Programme> entries=MeuGuia.parse(file(page,3000000),code,now);if(!entries.isEmpty())return cacheGuide(channel,new Guide(entries,page,"MeuGuia"),now);}catch(Exception ignored){}
    for (String url : SaimoGuide.feedUrls(config)) {
      try {
        String xml = file(url, 12_000_000);
        List<SaimoGuide.Programme> entries = SaimoGuide.programmes(xml, alias, now);
        if (entries.isEmpty() && !alias.equals(channel)) entries = SaimoGuide.programmes(xml, channel, now);
        if (!entries.isEmpty()) return cacheGuide(channel,new Guide(entries,website),now);
      } catch (Exception ignored) { }
    }
    return new Guide(Collections.emptyList(),page.isEmpty()?website:page,"");
  }

  private Guide cacheGuide(String channel,Guide guide,long now){synchronized(guideCache){guideCache.put(channel,guide);guideTimes.put(channel,now);while(guideCache.size()>32){String key=guideCache.keySet().iterator().next();guideCache.remove(key);guideTimes.remove(key);}}return guide;}

  List<JSONObject> search(String query,String type)throws Exception{
    String filter=searchKey(query);List<JSONObject> results=new ArrayList<>();String path=extra(type);
    if(!path.isEmpty()){
      for(JSONObject item:extraHeaders(type))if(searchKey(item.optString("name")).contains(filter))results.add(new JSONObject(item.toString()));return results;
    }
    try(BufferedReader in=reader(VIDEOS+"busca.txt",LARGE_TEXT_LIMIT)){for(String line;(line=in.readLine())!=null;){String[] cells=line.replace("\ufeff","").split("\t",-1);if(cells.length<3||!searchKey(cells[0]).contains(filter))continue;String kind="s".equals(cells[1])?"series":"movie";if(type!=null&&!type.equals(kind))continue;String letter=validLetter(cells[2])?cells[2]:initial(cells[0]);results.add(meta(kind,cells[0],cells.length>3?cells[3]:"",letter,""));}}
    return results;
  }

  /** Rebind saved entries to provider identity, never to a translated TMDB display year.
   * Keep the saved ID: progress and episode IDs must survive a provider chunk move. */
  private JSONObject restoreIdentity(JSONObject original)throws Exception {
    JSONObject out=new JSONObject(original.toString());String type=out.optString("type");
    if("movie".equals(type)||"live".equals(type)||"radio".equals(type))return out;
    String full=out.optString("_saimoName",out.optString("name")),letter=out.optString("_saimoLetter");
    if(!validLetter(letter))letter=initial(full);
    List<JSONObject> candidates=extra(type).isEmpty()?browse("series",letter):extraHeaders(type);
    JSONObject byId=null,byYear=null,unique=null;int sameName=0,yearMatches=0;
    String year=out.optString("_saimoYear",out.optString("year"));
    for(JSONObject candidate:candidates){
      if(candidate.optString("id").equals(out.optString("id")))byId=candidate;
      if(candidate.optString("_saimoName").equals(full)){
        unique=candidate;sameName++;
        if(candidate.optString("_saimoYear").equals(year)){byYear=candidate;yearMatches++;}
      }
    }
    JSONObject match=byId!=null?byId:yearMatches==1?byYear:!out.has("_saimoYear")&&sameName==1?unique:null;
    if(match!=null)for(String key:new String[]{"_saimoName","_saimoYear","_saimoLetter","_saimoChunk"})out.put(key,match.get(key));
    return out;
  }

  JSONObject resolve(JSONObject original) throws Exception {
    JSONObject meta = restoreIdentity(original);
    String type = meta.getString("type");
    if ("live".equals(type) || "radio".equals(type)) return meta;
    String full = meta.optString("_saimoName", meta.optString("name"));
    String year = meta.optString("_saimoYear",meta.optString("year"));
    String letter = meta.optString("_saimoLetter");
    if (!validLetter(letter)) letter = initial(full);
    Map<Integer, String> bases = bases(file(VIDEOS + "indice.txt", 200_000));
    if ("movie".equals(type)) {
      JSONArray sources = new JSONArray();
      try(BufferedReader in=reader(VIDEOS+listings(type,letter),LARGE_TEXT_LIMIT)){for(String line;(line=in.readLine())!=null;){
        String[] fields = line.split("\t", -1);
        if (!fields[0].equals(full)) continue;
        for (int i = 1; i < fields.length; i++) {
          int eq = fields[i].indexOf('=');
          if (eq > 0) addVideoSources(sources, fields[i].substring(eq + 1), fields[i].substring(0, eq), bases);
        }
        break;
      }
      }meta.put("streams", sources);
    } else {
      String path = extra(type);
      if (path.isEmpty()) {
        String chunk = meta.optString("_saimoChunk");
        if (!chunk.matches("[0-9]{1,5}")) throw new IOException("Série não encontrada no catálogo atual. Atualize o catálogo e tente novamente.");
        path = "series-" + encodedLetter(letter) + "-" + chunk + ".txt";
        meta.put("_saimoChunk", chunk);
      }
      meta.put("videos", episodes(reader(VIDEOS+path,LARGE_TEXT_LIMIT), meta.getString("id"), full, year, bases));
    }
    return meta;
  }

  static JSONArray episodes(String input, String id, String full, String year, Map<Integer, String> bases) throws Exception {
    return episodes(new StringReader(input),id,full,year,bases);
  }

  static JSONArray episodes(Reader input,String id,String full,String year,Map<Integer,String> bases)throws Exception{
    Map<String, JSONObject> items = new LinkedHashMap<>();
    boolean selected = false;
    try (BufferedReader in = input instanceof BufferedReader?(BufferedReader)input:new BufferedReader(input,32768)) {
      for (String line; (line = in.readLine()) != null;) {
        line=line.replace("\ufeff","");
        if (line.startsWith("@")) {
          if (selected) break;
          String[] key = line.substring(1).split("\t", -1);
          selected = key[0].equals(full) && (key.length > 1 ? key[1] : "").equals(year);
        } else if (selected) {
          String[] fields = line.split("\t", -1);
          if (fields.length < 4 || !fields[0].matches("[0-9]{1,4}") || !fields[1].matches("[0-9]{1,4}")) continue;
          int season = Integer.parseInt(fields[0]), episode = Integer.parseInt(fields[1]);
          String key = id + ":" + season + ":" + episode;
          JSONObject item = items.get(key);
          if (item == null) {
            item = new JSONObject().put("id", key).put("season", season).put("episode", episode)
                .put("streams", new JSONArray());
            items.put(key, item);
          }
          addVideoSources(item.getJSONArray("streams"), fields[3], fields[2], bases);
        }
      }
    }
    JSONArray out = new JSONArray();
    for (JSONObject item : items.values()) if (item.getJSONArray("streams").length() > 0) out.put(item);
    return out;
  }

  private static void addVideoSources(JSONArray output, String urls, String variant, Map<Integer, String> bases)
      throws JSONException {
    String name = "dub".equalsIgnoreCase(variant) ? "Dublado" : "leg".equalsIgnoreCase(variant) ? "Legendado" : variant;
    for (String item : urls.split(",")) {
      String url = mediaUrl(item, bases);
      if (url.isEmpty()) continue;
      JSONObject link = source(url, name, "", "");
      JSONObject hints = new JSONObject().put("bingeGroup", variant);
      link.put("behaviorHints", hints);
      appendUnique(output, link);
    }
  }

  static Map<Integer, String> bases(String input) {
    Map<Integer, String> bases = new HashMap<>();
    for (String line : lines(input)) {
      if (!line.startsWith("base:")) continue;
      String[] fields = line.substring(5).trim().split("\\s+", 2);
      if (fields.length == 2 && fields[0].matches("[0-9]{1,5}") && PlaybackRoutes.isWeb(fields[1]))
        bases.put(Integer.parseInt(fields[0]), fields[1].endsWith("/") ? fields[1] : fields[1] + "/");
    }
    return bases;
  }

  static String mediaUrl(String item, Map<Integer, String> bases) {
    String value = item.trim();
    if (PlaybackRoutes.isWeb(value)) return value;
    int colon = value.indexOf(':');
    if (colon <= 0 || !value.substring(0, colon).matches("[0-9]{1,5}")) return "";
    String base = bases.get(Integer.parseInt(value.substring(0, colon)));
    String suffix = value.substring(colon + 1);
    if (base == null || suffix.isEmpty()) return "";
    int query = suffix.indexOf('?');
    String path = query < 0 ? suffix : suffix.substring(0, query);
    String resolved = base + (path.substring(path.lastIndexOf('/') + 1).contains(".") ? suffix
        : path + ".mp4" + (query < 0 ? "" : suffix.substring(query)));
    return PlaybackRoutes.isWeb(resolved) ? resolved : "";
  }

  void populateArtwork(List<JSONObject> page) throws Exception {
    Map<String, JSONObject> needed = new HashMap<>();
    for (JSONObject item : page) {
      String kind = "movie".equals(item.optString("type")) ? "f" : "s";
      needed.put(kind + "\t" + item.optString("_saimoName"), item);
      String year = item.optString("year");
      if (!year.isEmpty()) needed.put(kind + "\t" + item.optString("name") + " (" + year + ")", item);
    }
    String content = optional(VIDEOS + "fichas.txt", 7_000_000);
    String images = "https://image.tmdb.org/t/p/w342";
    try (BufferedReader lines = new BufferedReader(new StringReader(content))) {
      for (String line; (line = lines.readLine()) != null;) {
        if (line.startsWith("capa:")) {
          String base = line.substring(5).trim();
          if (PlaybackRoutes.isWeb(base)) images = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        }
        String[] fields = line.split("\t", -1);
        if (fields.length < 4) continue;
        JSONObject item = needed.get(fields[0] + "\t" + fields[1]);
        if (item == null) continue;
        if (fields[2].matches("[0-9]+")) item.put("_tmdbId", fields[2]);
        String poster = fields[3];
        if (poster.startsWith("/")) poster = images + poster;
        if (PlaybackRoutes.isWeb(poster)) item.put("poster", poster);
        if (fields.length > 4 && !fields[4].isEmpty()) item.put("genres", new JSONArray(Arrays.asList(fields[4].split(","))));
      }
    }
  }

  private static String extra(String type) {
    if ("anime".equals(type)) return "redeflix/links-animes.txt";
    if ("dorama".equals(type)) return "redeflix/links-doramas.txt";
    return "";
  }

  private static String listings(String type, String letter) {
    return ("movie".equals(type) ? "filmes-" : "series-") + encodedLetter(letter) + ".txt";
  }

  private static boolean validLetter(String value) { return value.length() == 1 && LETTERS.contains(value); }

  private static String encodedLetter(String letter) {
    return !validLetter(letter) || "#".equals(letter) ? "%23" : letter;
  }

  static String initial(String title) {
    String key = searchKey(title).toUpperCase(Locale.ROOT);
    return !key.isEmpty() && validLetter(key.substring(0, 1)) ? key.substring(0, 1) : "#";
  }

  static String searchKey(String name) {
    return Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
        .trim().toLowerCase(Locale.ROOT);
  }

  private static String[] lines(String input) {
    return input.replace("\ufeff", "").replace("\r", "").split("\n");
  }
}
