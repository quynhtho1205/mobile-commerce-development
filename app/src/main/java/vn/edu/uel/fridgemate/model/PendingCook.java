package vn.edu.uel.fridgemate.model;

import org.json.JSONException;
import org.json.JSONObject;

/** Món người dùng đã bấm nấu nhưng chưa xác nhận để trừ kho. */
public class PendingCook {
    public String recipeId;
    public int people;
    public String meal;

    public PendingCook(String recipeId, int people, String meal) {
        this.recipeId = recipeId;
        this.people = people;
        this.meal = meal;
    }

    public String toJson() {
        try {
            return new JSONObject().put("recipe", recipeId).put("people", people).put("meal", meal).toString();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    public static PendingCook fromJson(String json) throws JSONException {
        JSONObject j = new JSONObject(json);
        return new PendingCook(j.getString("recipe"), j.getInt("people"), j.getString("meal"));
    }
}
