import {
  BarChart3,
  Bug,
  FileCode2,
  FlaskConical,
  GitBranch,
  History,
  LayoutDashboard,
  MessageSquareCode,
  ScanSearch,
  Settings,
  UserRound,
  type LucideIcon,
} from "lucide-react";

export interface NavItem {
  href: string;
  label: string;
  icon: LucideIcon;
}

export const NAV_SECTIONS: { title?: string; items: NavItem[] }[] = [
  { items: [{ href: "/dashboard", label: "Dashboard", icon: LayoutDashboard }] },
  {
    title: "Analyse",
    items: [
      { href: "/analysis", label: "Code Analysis", icon: ScanSearch },
      { href: "/review", label: "Code Review", icon: FileCode2 },
      { href: "/bugs", label: "Bug Detection", icon: Bug },
      { href: "/explain", label: "Code Explanation", icon: MessageSquareCode },
      { href: "/tests", label: "Test Generation", icon: FlaskConical },
      { href: "/github", label: "GitHub Repositories", icon: GitBranch },
    ],
  },
  {
    title: "Insights",
    items: [
      { href: "/analytics", label: "Analytics", icon: BarChart3 },
      { href: "/history", label: "Analysis History", icon: History },
    ],
  },
  {
    title: "Account",
    items: [
      { href: "/settings", label: "Settings", icon: Settings },
      { href: "/profile", label: "Profile", icon: UserRound },
    ],
  },
];
