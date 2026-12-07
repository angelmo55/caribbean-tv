package com.angel.caribbeantv;
/** A grid only exits left from its first column, including incomplete final rows. */
final class CategoryFocus {
 static boolean enterCategories(int selected,int columns){return selected<0||selected%Math.max(1,columns)==0;}
}
