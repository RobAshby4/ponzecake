(ns ponzecake.core
  (:require [ponzecake.recipe-data :as recipe-data])
  (:gen-class))

(defn -main [& args]
  (loop []
    (println "Enter item name to lookup")
    (flush)
    (let [user-in (read-line)]
      (recipe-data/get-recipe-from-name user-in))
    (recur)))
