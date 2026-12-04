/**
 * The hosts a Vite dev server answers besides `localhost`, as `server.allowedHosts` takes them.
 *
 * Vite admits `localhost` and `*.localhost` only. `.local.neckar.dev` admits `local.neckar.dev` and every subdomain of it, so the hosts of every worktree slot
 * (`patterns.local.neckar.dev`, `patterns3.local.neckar.dev`, `admin.patterns3.local.neckar.dev`) pass without a list of them; Vite reads no wildcard such as `*.local.neckar.dev`.
 */
export const localDevAllowedHosts: string[] = [".local.neckar.dev"];
