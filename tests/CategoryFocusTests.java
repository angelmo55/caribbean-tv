package com.angel.caribbeantv;
public final class CategoryFocusTests {
 static int checks;static void ok(boolean test,String message){if(!test)throw new AssertionError(message);checks++;System.out.println("OK · "+message);}
 public static void main(String[] args){
  ok(CategoryFocus.enterCategories(0,4),"First poster can return directly to categories");
  ok(!CategoryFocus.enterCategories(1,4),"Second poster navigates within grid instead of exiting early");
  ok(!CategoryFocus.enterCategories(3,4),"Last column keeps normal within-row left navigation");
  ok(CategoryFocus.enterCategories(4,4),"First poster on second row returns to categories");
  ok(CategoryFocus.enterCategories(76,4),"Offscreen rows follow the same category boundary");
  ok(CategoryFocus.enterCategories(78,3),"Incomplete final row retains first-column navigation");
  ok(!CategoryFocus.enterCategories(79,3),"Incomplete row's second poster still moves left locally");
  ok(CategoryFocus.enterCategories(-1,4),"Missing selection never blocks exit from grid");
  ok(CategoryFocus.enterCategories(5,1),"Single-column layout can return from every poster");
  ok(CategoryFocus.enterCategories(0,0),"Initial auto-fit column count is safe");
  System.out.println("PASS: "+checks+" category / poster-grid navigation boundary checks.");
 }
}
