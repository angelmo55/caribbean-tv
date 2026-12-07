package com.angel.caribbeantv;
import org.json.*;import java.util.*;
final class PlaybackSession {
 final JSONObject parent;final List<JSONObject> queue;final boolean live;int index,source;
 PlaybackSession(JSONObject parent,List<JSONObject> queue,int index,boolean live){this.parent=parent;this.queue=new ArrayList<>(queue);this.index=Math.max(0,Math.min(index,queue.size()-1));this.live=live;}
 JSONObject item(){return queue.get(index);}List<JSONObject> sources(){return Repository.array(item().optJSONArray("streams"));}
 int neighbor(int direction){if(queue.size()<2)return -1;for(int step=1;step<queue.size();step++){int next=index+direction*step;if(live)next=(next%queue.size()+queue.size())%queue.size();else if(next<0||next>=queue.size())return -1;if(queue.get(next).optJSONArray("streams")!=null&&queue.get(next).optJSONArray("streams").length()>0)return next;}return -1;}
 String title(){if(live||"movie".equals(parent.optString("type")))return item().optString("name",parent.optString("name"));return parent.optString("name")+" · T"+item().optInt("season")+" E"+item().optInt("episode");}
 String progressKey(){return "progress:"+item().optString("id",parent.optString("id"));}
}
