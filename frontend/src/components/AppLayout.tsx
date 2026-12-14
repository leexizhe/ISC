import { AppShell, Burger, Group, NavLink, Stack, Text, ThemeIcon, Button } from '@mantine/core'
import { useDisclosure } from '@mantine/hooks'
import {
  IconAnchor,
  IconCalendarEvent,
  IconClipboardList,
  IconLayoutDashboard,
  IconLogout,
  IconMail,
  IconSchool,
  IconUserPlus,
  IconUsers,
} from '@tabler/icons-react'
import { NavLink as RouterNavLink, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'

const NAV = [
  { to: '/', label: 'Dashboard', icon: IconLayoutDashboard },
  { to: '/register', label: 'New Registration', icon: IconUserPlus },
  { to: '/pending', label: 'Pending List', icon: IconClipboardList },
  { to: '/sessions', label: 'Exam Sessions', icon: IconCalendarEvent },
  { to: '/participants', label: 'Participants', icon: IconUsers },
  { to: '/emails', label: 'Email Log', icon: IconMail },
  { to: '/courses', label: 'Courses', icon: IconSchool },
]

export function AppLayout() {
  const [opened, { toggle, close }] = useDisclosure()
  const { user, logout } = useAuth()
  const { pathname } = useLocation()

  return (
    <AppShell
      header={{ height: 60 }}
      navbar={{ width: 240, breakpoint: 'sm', collapsed: { mobile: !opened } }}
      padding="md"
    >
      <AppShell.Header bg="#0b2a4a" c="white">
        <Group h="100%" px="md" justify="space-between" wrap="nowrap">
          <Group gap="sm" wrap="nowrap">
            <Burger
              opened={opened}
              onClick={toggle}
              hiddenFrom="sm"
              size="sm"
              color="white"
              aria-label="Toggle navigation"
            />
            <ThemeIcon color="yellow.6" variant="filled" radius="xl">
              <IconAnchor size={18} />
            </ThemeIcon>
            <div>
              <Text fw={700} lh={1.1}>
                Integrated Simulation Centre
              </Text>
              <Text size="xs" c="gray.4" lh={1.1} visibleFrom="xs">
                Registration Counter
              </Text>
            </div>
          </Group>
          <Group gap="xs" wrap="nowrap">
            <Text size="sm" visibleFrom="sm">
              {user?.displayName}
            </Text>
            <Button variant="subtle" color="gray.0" size="xs" leftSection={<IconLogout size={16} />} onClick={logout}>
              Log out
            </Button>
          </Group>
        </Group>
      </AppShell.Header>

      <AppShell.Navbar p="sm">
        <Stack gap={2}>
          {NAV.map(({ to, label, icon: Icon }) => (
            <NavLink
              key={to}
              component={RouterNavLink}
              to={to}
              label={label}
              leftSection={<Icon size={18} />}
              active={to === '/' ? pathname === '/' : pathname.startsWith(to)}
              onClick={close}
            />
          ))}
        </Stack>
      </AppShell.Navbar>

      <AppShell.Main bg="gray.0">
        <Outlet />
      </AppShell.Main>
    </AppShell>
  )
}
