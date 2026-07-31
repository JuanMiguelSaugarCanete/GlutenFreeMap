import { afterEach } from "vitest";
import { cleanup } from "@testing-library/react";
import "@testing-library/jest-dom/vitest";
if (typeof URL.createObjectURL !== "function") { URL.createObjectURL = () => "blob:mock-" + Math.random().toString(36).slice(2); }
if (typeof URL.revokeObjectURL !== "function") { URL.revokeObjectURL = () => {} }
// El entorno (Node experimental webstorage) deja un localStorage vacio sin API; instalamos un mock funcional.
if (typeof globalThis.localStorage === "undefined" || typeof globalThis.localStorage.setItem !== "function") {
  const store = new Map();
  const storage = {
    getItem: (k) => (store.has(k) ? store.get(k) : null),
    setItem: (k, v) => store.set(k, String(v)),
    removeItem: (k) => { store.delete(k); },
    clear: () => { store.clear(); },
    key: (i) => Array.from(store.keys())[i] ?? null,
    get length() { return store.size; }
  };
  Object.defineProperty(globalThis, "localStorage", { value: storage, configurable: true, writable: true });
  if (typeof window !== "undefined" && (typeof window.localStorage === "undefined" || typeof window.localStorage.setItem !== "function")) {
    Object.defineProperty(window, "localStorage", { value: storage, configurable: true, writable: true });
  }
}
afterEach(() => cleanup());
