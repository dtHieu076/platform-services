export interface SidebarMenuItem {
  label: string;
  route?: string;
  icon?: string; // Tên của icon sẽ được ánh xạ qua file cấu hình global
  readonly exact?: boolean;
  children?: SidebarMenuItem[]; // Hỗ trợ menu con lồng nhau
}