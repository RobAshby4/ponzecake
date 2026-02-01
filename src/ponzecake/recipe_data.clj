(ns ponzecake.recipe-data
  (:require [clojure.data.json :as json]
            [clojure.string :as string]
            [clojure.java.io :as io])
  (:gen-class))

; banana ponzecake row_id 5598 item_id 44083
(def recipe-endpoint "https://v2.xivapi.com/api/sheet/Recipe/")
(def recipe-row-id-endpoint "https://v2.xivapi.com/api/search?sheets=Recipe&query=ItemResult=")
(def item-id-file-name "items.json")
; (def test-item-id-file-name "items-subset.json")

(def item-id-file
  (-> item-id-file-name
      (io/resource)
      (io/file)
      (slurp)
      (json/read-str :key-fn keyword)))

(defn fetch-endpoint [endpoint endval]
  (-> (str endpoint endval)
      (slurp)
      (json/read-str :key-fn keyword)))

(def selected-language :en)

(defn get-name-from-id [id]
  (cond
    (keyword? id) (selected-language (id item-id-file))
    (int? id) (get-name-from-id (keyword (str id)))
    (string? id) (get-name-from-id (keyword  id))
    :else (throw (Exception. (str "Invalid item id provided: " id)))))

(def item-names
  (mapv get-name-from-id (range 1 (count item-id-file))))

(defn query-name [input]
  (filterv #(string/includes? (string/lower-case %) (string/lower-case input)) item-names))

(defn get-id-from-name
  [item-name]
  (loop [id-name-map item-id-file]
    (cond (not (empty? id-name-map))
          (if (= item-name (selected-language (get (first id-name-map) 1)))
            (get (first id-name-map) 0)
            (recur (rest id-name-map))))))

(defn get-recipe-data [row-id]
  (:fields (fetch-endpoint recipe-endpoint row-id)))

(defn extract-recipe [data]
  (let [amounts (:AmountIngredient data)
        ingredients (map #(keyword (str (:value %))) (:Ingredient data))]
    (zipmap ingredients amounts)))

(defn get-row-id [item-id]
  (-> (cond
        (int? item-id) (fetch-endpoint recipe-row-id-endpoint item-id)
        (keyword? item-id) (fetch-endpoint recipe-row-id-endpoint (parse-long (name item-id)))
        (string? item-id) (fetch-endpoint recipe-row-id-endpoint (parse-long item-id)))
      (:results)
      (get 0)
      (:row_id)))

(defn print-recipe [ing-count-map]
  (println "--------------------------------------------")
  (doseq [ing-count ing-count-map]
    (cond
      (and
       (not (= :0 (key ing-count)))
       (>   (val ing-count) 0)
       (<=  (val ing-count) (count item-id-file)))
      (println (str (val ing-count)) " | " (get-name-from-id (key ing-count))))))

(defn get-recipe-from-name [name]
  (->> name
       (get-id-from-name)
       (get-row-id)
       (get-recipe-data)
       (extract-recipe)
       (print-recipe)))
