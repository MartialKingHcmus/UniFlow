import "./bootstrap.ts";
import { createHandler } from "./handler.ts";
import { PrivateStorage } from "./storage.ts";

Deno.serve(createHandler(new PrivateStorage(
  Deno.env.get("SUPABASE_URL") ?? "", Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "",
)));
